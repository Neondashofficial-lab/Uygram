package com.example.data

object UygramConstants {
    const val STORAGE_PREFS_NAME = "tg_private_sandbox_v1"
    const val STORAGE_KEY_STATE = "state_json"

    val AVATARS = listOf("😎", "🦊", "👾", "🐉", "🧸", "⚡", "🐺", "🦄", "🎭", "🪐", "🍓", "👑")
    val BADGES = listOf("✦", "💎", "👑", "🔥", "🚀", "★", "⚡", "❖", "✿", "♛", "☀", "☾")
    val STICKERS = listOf("🧸", "💎", "🚀", "🔥", "🎉", "❤️", "👑", "✨")
    val REACTIONS = listOf("❤️", "🔥", "👍", "😂", "💎", "✨")

    val GIFTS = listOf(
        GiftItem(id = "bear", emoji = "🧸", name = "Плюшевый Мишка", price = 150),
        GiftItem(id = "heart", emoji = "💝", name = "Сердце", price = 250),
        GiftItem(id = "rocket", emoji = "🚀", name = "Ракета", price = 500),
        GiftItem(id = "crown", emoji = "👑", name = "Корона", price = 1000),
        GiftItem(id = "gem", emoji = "💎", name = "Кристалл", price = 1500),
        GiftItem(id = "cake", emoji = "🎂", name = "Торт", price = 300),
    )

    val SEED_CHATS = listOf(
        UygramChat(
            id = "saved",
            type = "saved",
            folder = "all",
            title = "Избранное",
            avatar = "🔖",
            badge = "✦",
            lastMessage = "Заметки и пересланные подарки",
            lastTime = "сейчас",
            pinned = "",
            prompt = "",
        ),
        UygramChat(
            id = "ai_nova",
            type = "ai",
            folder = "ai",
            title = "Нова",
            avatar = "✨",
            badge = "💎",
            lastMessage = "Привет! Хочешь поболтать или скинуть подарок?",
            lastTime = "19:40",
            pinned = "",
            prompt = "Дружелюбный собеседник, любит шутить и дарить подарки.",
        ),
        UygramChat(
            id = "user_lex",
            type = "ai",
            folder = "ai",
            title = "Алекс",
            avatar = "🎧",
            badge = "👑",
            lastMessage = "Здарова, я тут! Пиши, если что.",
            lastTime = "19:45",
            pinned = "",
            prompt = "Расслабленный друг, общается коротко и живо.",
        ),
        UygramChat(
            id = "bot_stars",
            type = "bot",
            folder = "bots",
            title = "Drop Bot",
            avatar = "🤖",
            badge = "⚡",
            lastMessage = "Напиши «подари подарок» — проверю удачу.",
            lastTime = "19:50",
            pinned = "",
            prompt = "Бот-раздатчик виртуальных подарков.",
        ),
        UygramChat(
            id = "grp_squad",
            type = "group",
            folder = "groups",
            title = "Ночной Squad",
            avatar = "🌌",
            badge = "🔥",
            lastMessage = "Кто онлайн? Залетайте в тест.",
            lastTime = "20:01",
            pinned = "",
            prompt = "Весёлая компания в общем чате.",
        ),
        UygramChat(
            id = "chn_drops",
            type = "channel",
            folder = "channels",
            title = "Neon Feed",
            avatar = "📡",
            badge = "★",
            lastMessage = "Обновление песочницы: реакции и подарки активны.",
            lastTime = "20:05",
            pinned = "",
            prompt = "Лента новостей.",
        ),
    )
}
