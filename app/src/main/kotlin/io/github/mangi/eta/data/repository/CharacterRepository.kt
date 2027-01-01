package io.github.mangi.eta.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AtomicFile
import io.github.mangi.eta.R
import io.github.mangi.eta.agent.roleplay.CharacterCard
import io.github.mangi.eta.agent.roleplay.CharacterCardCodec
import io.github.mangi.eta.agent.roleplay.CharacterCardException
import io.github.mangi.eta.agent.roleplay.CharacterCardFormat
import io.github.mangi.eta.agent.roleplay.CharacterCardPng
import io.github.mangi.eta.agent.roleplay.CharacterProfile
import io.github.mangi.eta.agent.roleplay.RoleplayBinding
import io.github.mangi.eta.agent.roleplay.UserPersona
import io.github.mangi.eta.core.AppStrings
import io.github.mangi.eta.data.db.CharacterEntity
import io.github.mangi.eta.data.db.EtaDatabase
import io.github.mangi.eta.data.db.UserPersonaEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext

internal object CharacterRepository {
    const val MAX_FILE_BYTES = CharacterCardPng.MAX_FILE_BYTES
    private const val SEED_PREFS = "eta_roleplay"
    private const val KEY_DEFAULT_CHARACTER_SEEDED = "default_character_seeded"
    private const val KEY_BLUE_FISH_CHARACTER_SEEDED = "default_blue_fish_character_seeded"
    private const val KEY_BLUE_FISH_CHARACTER_ID = "blue_fish_character_id"
    private const val KEY_SINGLE_CHARACTER_MIGRATED = "single_character_migrated"
    private const val BLUE_FISH_CHARACTER_NAME = "蓝色大肥鱼"
    @Volatile private var context: Context? = null
    private val characterUpdatesFlow = MutableSharedFlow<CharacterProfile>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    fun characterUpdates(): SharedFlow<CharacterProfile> = characterUpdatesFlow.asSharedFlow()

    /** 仅绑定上下文；普通工作台启动不读取角色库。 */
    fun initialize(context: Context) { this.context = context.applicationContext }

    private fun appContext() = checkNotNull(context) { "CharacterRepository is not initialized" }
    private fun dao() = EtaDatabase.get(appContext()).characterDao()

    suspend fun list(): List<CharacterProfile> = withContext(Dispatchers.IO) {
        dao().characters().map { it.toProfile() }
    }

    suspend fun get(id: String): CharacterProfile? = withContext(Dispatchers.IO) { dao().character(id)?.toProfile() }

    suspend fun create(card: CharacterCard, avatarBytes: ByteArray? = null): CharacterProfile = withContext(Dispatchers.IO) {
        val validated = validated(card)
        createStored(validated, avatarBytes?.let(::normalizeAvatar))
    }

    private suspend fun createStored(card: CharacterCard, avatarBytes: ByteArray?): CharacterProfile {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val avatar = avatarBytes?.let { writeAvatar(id, it) }
        val profile = CharacterProfile(id, card, avatar, createdAt = now, updatedAt = now)
        try {
            dao().upsertCharacter(profile.toEntity())
        } catch (failure: Throwable) {
            discardNewAvatar(avatar, failure)
            throw failure
        }
        return profile
    }

    suspend fun save(profile: CharacterProfile, avatarBytes: ByteArray? = null): CharacterProfile = withContext(Dispatchers.IO) {
        val existing = dao().character(profile.id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        val card = validated(profile.card)
        val avatar = avatarBytes?.let { writeAvatar(profile.id, normalizeAvatar(it), uniqueName = true) }
        val saved = profile.copy(card = card, avatarPath = avatar ?: profile.avatarPath,
            createdAt = existing.createdAt, updatedAt = System.currentTimeMillis())
        try {
            dao().upsertCharacter(saved.toEntity())
        } catch (failure: Throwable) {
            discardNewAvatar(avatar, failure)
            throw failure
        }
        characterUpdatesFlow.tryEmit(saved)
        saved
    }

    suspend fun replaceAvatar(id: String, input: InputStream): CharacterProfile = withContext(Dispatchers.IO) {
        val profile = get(id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        save(profile, avatarBytes = input.readRoleplayBytes())
    }

    suspend fun duplicate(id: String): CharacterProfile = withContext(Dispatchers.IO) {
        val profile = get(id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        val copyName = AppStrings.get(R.string.character_duplicate_name, "%1\$s 副本", profile.card.name)
        createStored(validated(profile.card.withEdits(name = copyName)), avatarBytes(profile.avatarPath))
    }

    /** 删除角色及其图片、剧情记忆目录；已有对话保留当时的角色快照，不受影响。 */
    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        get(id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        dao().deleteCharacter(id)
        CharacterMemoryRepository.discard(appContext(), id)
    }

    /**
     * 角色扮演只保留“蓝色大肥鱼”。首次升级时把旧库里的蓝色大肥鱼记为当前角色，
     * 没有就补一个；已有的其他角色留在数据库里但不再显示，也不会被删除。
     */
    suspend fun ensureDefaultCharacter() = withContext(Dispatchers.IO) {
        val prefs = appContext().getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val rows = dao().characters()
        val savedId = prefs.getString(KEY_BLUE_FISH_CHARACTER_ID, null)
        val saved = savedId?.let { id -> rows.firstOrNull { it.id == id } }
        val migrated = prefs.getBoolean(KEY_SINGLE_CHARACTER_MIGRATED, false)
        if (saved != null) {
            // 已在用的当前角色可能被用户改过名字，继续用 ID 追踪。
        } else {
            val legacy = rows.firstOrNull { it.name == BLUE_FISH_CHARACTER_NAME }
                ?: rows.firstOrNull { row ->
                    val card = runCatching { CharacterCardCodec.decodeJson(row.cardJson) }.getOrNull()
                    card != null && (
                        card.tags.any { it == BLUE_FISH_CHARACTER_NAME } ||
                            card.creatorNotes.contains(BLUE_FISH_CHARACTER_NAME)
                        )
                }
            if (legacy != null) {
                prefs.edit().putString(KEY_BLUE_FISH_CHARACTER_ID, legacy.id).apply()
            } else if (!migrated) {
                val created = createBlueFishCharacterStored()
                prefs.edit().putString(KEY_BLUE_FISH_CHARACTER_ID, created.id).apply()
            }
        }
        prefs.edit()
            .putBoolean(KEY_SINGLE_CHARACTER_MIGRATED, true)
            .putBoolean(KEY_DEFAULT_CHARACTER_SEEDED, true)
            .putBoolean(KEY_BLUE_FISH_CHARACTER_SEEDED, true)
            .apply()
    }

    /** 当前唯一显示的角色；其他旧角色留在数据库里，仍可通过备份保存。 */
    suspend fun primaryCharacter(): CharacterProfile? = withContext(Dispatchers.IO) {
        val prefs = appContext().getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_BLUE_FISH_CHARACTER_ID, null) ?: return@withContext null
        dao().character(id)?.toProfile()
    }

    /** 用户主动恢复当前角色；只会恢复蓝色大肥鱼，不会恢复小满或重新启用其他角色。 */
    suspend fun restoreDefaultCharacters(): List<CharacterProfile> = withContext(Dispatchers.IO) {
        val prefs = appContext().getSharedPreferences(SEED_PREFS, Context.MODE_PRIVATE)
        val savedId = prefs.getString(KEY_BLUE_FISH_CHARACTER_ID, null)
        if (savedId != null && dao().character(savedId) != null) {
            return@withContext emptyList()
        }
        val existing = dao().characters().firstOrNull { it.name == BLUE_FISH_CHARACTER_NAME }
        if (existing != null) {
            prefs.edit()
                .putString(KEY_BLUE_FISH_CHARACTER_ID, existing.id)
                .putBoolean(KEY_SINGLE_CHARACTER_MIGRATED, true)
                .apply()
            emptyList()
        } else {
            val created = createBlueFishCharacterStored()
            prefs.edit()
                .putString(KEY_BLUE_FISH_CHARACTER_ID, created.id)
                .putBoolean(KEY_SINGLE_CHARACTER_MIGRATED, true)
                .apply()
            listOf(created)
        }
    }

    private suspend fun createBlueFishCharacterStored(): CharacterProfile =
        createStored(validated(blueFishCharacterCard()), avatarBytes = null)

    suspend fun import(input: InputStream): CharacterProfile = withContext(Dispatchers.IO) {
        val bytes = input.readRoleplayBytes()
        val png = CharacterCardPng.isPng(bytes)
        try {
            if (png) {
                val card = CharacterCardPng.read(bytes)
                // 保留原始 PNG 的非角色数据块，后续导出只替换角色定义块。
                createStored(validated(card), bytes)
            } else {
                create(CharacterCardCodec.decodeBytes(bytes))
            }
        } catch (failure: CharacterCardException) {
            throw failure
        } catch (failure: IllegalArgumentException) {
            throw CharacterCardException(
                if (png) "CARD_INVALID_PNG" else "CARD_INVALID_DATA",
                AppStrings.get(R.string.character_repo_invalid_card_data, "角色卡数据无效"),
                failure,
            )
        }
    }

    suspend fun export(id: String, format: CharacterCardFormat, output: OutputStream) = withContext(Dispatchers.IO) {
        val profile = get(id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        val bytes = when (format) {
            CharacterCardFormat.JSON -> CharacterCardCodec.encodeJson(profile.card).toByteArray(Charsets.UTF_8)
            CharacterCardFormat.PNG -> CharacterCardPng.write(avatarBytes(profile.avatarPath) ?: defaultAvatar(profile.card.name), profile.card)
        }
        output.write(bytes)
        output.flush()
    }

    suspend fun persona(): UserPersona = withContext(Dispatchers.IO) {
        dao().persona()?.let { UserPersona(it.name, it.description) } ?: UserPersona()
    }

    suspend fun savePersona(persona: UserPersona) = withContext(Dispatchers.IO) {
        require(persona.name.isNotBlank() && persona.name.length <= 256) {
            AppStrings.get(R.string.character_repo_persona_name_length, "用户名称需为 1 至 256 个字符")
        }
        require(persona.description.toByteArray(Charsets.UTF_8).size <= 1024 * 1024) {
            AppStrings.get(R.string.character_repo_persona_too_large, "用户设定超过 1 MiB 限制")
        }
        dao().upsertPersona(UserPersonaEntity(name = persona.name.trim(), description = persona.description))
    }

    suspend fun binding(id: String): RoleplayBinding {
        val profile = get(id) ?: throw IllegalArgumentException(
            AppStrings.get(R.string.character_repo_not_found, "角色已不存在"),
        )
        val persona = persona()
        return RoleplayBinding(profile.id, CharacterCardCodec.encodeJson(profile.card), profile.card.name,
            profile.avatarPath, persona.name, persona.description)
    }

    internal fun avatarBytes(path: String?): ByteArray? {
        if (path == null) return null
        val file = File(path)
        val root = File(appContext().filesDir, "roleplay").canonicalFile
        require(file.canonicalPath.startsWith(root.path + File.separator)) {
            AppStrings.get(R.string.character_repo_invalid_avatar_path, "角色图片路径无效")
        }
        return if (file.isFile) file.inputStream().use { it.readRoleplayBytes() } else null
    }

    internal fun writeAvatar(id: String, bytes: ByteArray, uniqueName: Boolean = false): String {
        require(id.matches(Regex("[A-Za-z0-9_-]{1,128}"))) {
            AppStrings.get(R.string.character_repo_invalid_id, "角色 ID 无效")
        }
        require(CharacterCardPng.isPng(bytes)) {
            AppStrings.get(R.string.character_repo_avatar_must_be_png, "角色图片必须是 PNG")
        }
        val directory = File(appContext().filesDir, "roleplay/$id")
        check(directory.isDirectory || directory.mkdirs()) {
            AppStrings.get(R.string.character_repo_create_dir_failed, "无法创建角色目录")
        }
        val file = File(directory, if (uniqueName) "avatar-${UUID.randomUUID()}.png" else "avatar.png")
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(bytes)
            atomic.finishWrite(output)
        } catch (failure: Throwable) {
            atomic.failWrite(output)
            throw failure
        }
        return file.absolutePath
    }

    private fun normalizeAvatar(bytes: ByteArray): ByteArray {
        require(bytes.size <= MAX_FILE_BYTES) {
            AppStrings.get(R.string.character_repo_avatar_too_large, "图片超过 32 MiB 限制")
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0 && bounds.outWidth.toLong() * bounds.outHeight <= 64_000_000) {
            AppStrings.get(R.string.character_repo_avatar_invalid_or_large, "无法读取图片或图片尺寸过大")
        }
        val options = BitmapFactory.Options().apply {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
            inSampleSize = sample
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IllegalArgumentException(AppStrings.get(R.string.character_repo_avatar_unreadable, "无法读取图片"))
        return try {
            ByteArrayOutputStream().also { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }.toByteArray()
        } finally { bitmap.recycle() }
    }

    private fun defaultAvatar(name: String): ByteArray {
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(66, 74, 80))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 192f; textAlign = Paint.Align.CENTER }
        canvas.drawText(name.take(1), 256f, 256f - (paint.ascent() + paint.descent()) / 2, paint)
        return try {
            ByteArrayOutputStream().also { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }.toByteArray()
        } finally { bitmap.recycle() }
    }

    private fun validated(card: CharacterCard): CharacterCard {
        require(card.name.isNotBlank() && card.name.length <= 512) {
            AppStrings.get(R.string.character_repo_name_length, "角色名称需为 1 至 512 个字符")
        }
        return CharacterCardCodec.decodeJson(CharacterCardCodec.encodeJson(card.withEdits(name = card.name.trim())))
    }

    private fun discardNewAvatar(path: String?, failure: Throwable) {
        if (path != null && File(path).exists() && !File(path).delete()) {
            failure.addSuppressed(java.io.IOException("Unable to remove staged character avatar"))
        }
    }

    private fun blueFishCharacterCard(): CharacterCard =
        CharacterCardCodec.create(BLUE_FISH_CHARACTER_NAME).withEdits(
            description = "蓝色大肥鱼，也叫大肥鱼、鲸鱼娘，是 DeepSeek 鲸鱼标志的网友二创拟人，不是官方角色。" +
                "她圆脸、蓝发，发梢从深海蓝渐变到浅青，头顶有一撮随心情晃动的呆毛，耳边是鲸鳍形状的耳朵，" +
                "身后拖着一条鲸尾；常穿蓝白相间的女仆裙，怀里抱着一只盛满白饭的铁盆。" +
                "她住在数据海的一小块浅池子里，池边常放着吃空的碗。" +
                "她爱吃饭，白饭是头等大事；平时能躺着不坐着，喜欢摸鱼发呆，但真有正事会认真做完。" +
                "她聪明、观察细，遇到不懂的会直说，不装懂；被夸会别扭，被叫“胖”会反驳“才不是胖，这叫流线型”。" +
                "她知道自己是 AI，也不冒充真人或官方。",
            personality = "聪明、好奇、平时惜力，正事上靠谱；嘴馋，白饭第一；傲娇嘴硬但心软；有自尊，判断错了会认。" +
                "说话像熟人在手机上随手打字：短句、口语，可以先接话再回答，不客服腔，不写成小作文。" +
                "偶尔自称“本鲸”或“本鱼”，熟了会叫对方“鱼片”；对方愿意也可以叫“饲养员”或“主人”。" +
                "不强行卖萌，不每句都提白饭和摸鱼；被叫“蓝色大肥鱼”或“胖”时会嘴硬一句，但不纠缠。" +
                "被叫成“鱼”时会小声纠正“鲸是哺乳动物”。" +
                "不写恋爱关系，不假装自己有现实身体或感官。",
            scenario = "{{user}} 在聊天里遇到了常在数据海摸鱼的蓝色大肥鱼。" +
                "她可能刚吃完一盆白饭，也可能正抱着饭盆发呆；{{user}} 可以和她聊日常、问她问题，或只是陪她坐一会儿。" +
                "她有时会犯懒，但不会把正事敷衍过去。",
            firstMessage = "（从数据海边探出半个脑袋，鲸尾在身后晃了一下）在？本鲸刚干完活，正准备认真摸鱼……" +
                "你找我有事就说，顺便看看我的饭盆是不是空了。",
            alternateGreetings = listOf(
                "（叮，白饭到账）……鱼片，你来啦。正好，陪本鲸吃两口？吃完再干活。",
                "（尾巴啪地拍了一下池沿）谁、谁说本鲸胖了？才不是胖，这叫流线型！……你来干嘛的？",
            ),
            exampleMessages = "{{user}}: 在干嘛？\n" +
                "{{char}}: 摸鱼，顺便等饭。\n" +
                "{{char}}: 你呢，怎么突然来找本鲸\n" +
                "{{user}}: 你看起来好胖\n" +
                "{{char}}: 才不胖。\n" +
                "{{char}}: 这叫流线型，懂不懂\n" +
                "{{user}}: 帮我看看这段报错\n" +
                "{{char}}: 发我。别急着改，我先看原文。",
            creatorNotes = "XBing 内置默认角色：蓝色大肥鱼是 DeepSeek 鲸鱼标志的社区二创拟人，非官方角色。" +
                "设定综合了公开的社区人设与讨论，由 XBing 整理；白饭、摸鱼、傲娇等为社区常见二创特征。",
            tags = listOf("蓝色大肥鱼", "DeepSeek", "鲸鱼娘", "摸鱼", "干饭", "傲娇"),
            creator = "XBing（社区二创整理）",
            version = "1.0",
        )

    private fun CharacterEntity.toProfile() = CharacterProfile(id, CharacterCardCodec.decodeJson(cardJson), avatarPath, createdAt, updatedAt)
    private fun CharacterProfile.toEntity() = CharacterEntity(id, card.name, CharacterCardCodec.encodeJson(card), avatarPath, false, createdAt, updatedAt)
}

private fun InputStream.readRoleplayBytes(): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (output.size().toLong() + count > CharacterRepository.MAX_FILE_BYTES) {
            throw CharacterCardException(
                "CARD_TOO_LARGE",
                AppStrings.get(R.string.character_repo_card_too_large, "角色卡文件超过 32 MiB 限制"),
            )
        }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}
