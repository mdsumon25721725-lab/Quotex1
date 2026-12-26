package com.example.ui.localization

import com.example.model.AppLanguage
import com.example.model.CandleGuideItem
import com.example.model.PatternType
import com.example.model.SignalDirection
import com.example.model.ZoneGuideItem
import com.example.model.ZoneType

object AppStrings {
    fun t(lang: AppLanguage, bn: String, en: String): String =
        if (lang == AppLanguage.BN) bn else en

    fun directionBadge(lang: AppLanguage, direction: SignalDirection): String = when (direction) {
        SignalDirection.CALL -> t(lang, "CALL • আপ (ঊর্ধ্বমুখী)", "CALL • UP")
        SignalDirection.PUT -> t(lang, "PUT • ডাউন (নিম্নমুখী)", "PUT • DOWN")
        SignalDirection.WAIT -> t(lang, "WAIT • অপেক্ষা করুন", "WAIT • NEUTRAL")
    }

    fun directionShort(lang: AppLanguage, direction: SignalDirection): String = when (direction) {
        SignalDirection.CALL -> t(lang, "আপ (CALL)", "CALL UP")
        SignalDirection.PUT -> t(lang, "ডাউন (PUT)", "PUT DOWN")
        SignalDirection.WAIT -> t(lang, "অপেক্ষা", "WAIT")
    }

    val candleGuides: List<CandleGuideItem> = listOf(
        CandleGuideItem(
            id = "bullish_engulfing",
            patternType = PatternType.BULLISH_ENGULFING,
            nameBn = "বুলিশ এঙ্গালফিং (Bullish Engulfing)",
            nameEn = "Bullish Engulfing",
            signal = SignalDirection.CALL,
            winStrengthPercent = 78,
            shortDescBn = "ছোট লাল ক্যান্ডেলকে বড় সবুজ ক্যান্ডেল পুরোপুরি ঢেকে ফেলে।",
            shortDescEn = "A large green candle completely engulfs the previous small red candle.",
            howToReadBn = "সাপোর্ট জোনের কাছাকাছি এটি তৈরি হলে বায়ারদের চাপ অনেক বেড়ে গেছে—পরের ক্যান্ডেল উপরে যাওয়ার সম্ভাবনা বেশি।",
            howToReadEn = "Strongest near a support zone; indicates buyers overwhelmed sellers and upward momentum is building."
        ),
        CandleGuideItem(
            id = "bearish_engulfing",
            patternType = PatternType.BEARISH_ENGULFING,
            nameBn = "বেয়ারিশ এঙ্গালফিং (Bearish Engulfing)",
            nameEn = "Bearish Engulfing",
            signal = SignalDirection.PUT,
            winStrengthPercent = 77,
            shortDescBn = "ছোট সবুজ ক্যান্ডেলকে বড় লাল ক্যান্ডেল পুরোপুরি ঢেকে ফেলে।",
            shortDescEn = "A large red candle completely engulfs the previous small green candle.",
            howToReadBn = "রেজিস্ট্যান্স জোনের কাছে তৈরি হলে সেলাররা নিয়ন্ত্রণ নিয়েছে—পরের ক্যান্ডেল নিচে নামার সম্ভাবনা বেশি।",
            howToReadEn = "Strongest near resistance; signals sellers stepped in aggressively and price may reverse downward."
        ),
        CandleGuideItem(
            id = "hammer",
            patternType = PatternType.HAMMER,
            nameBn = "হ্যামার (Hammer)",
            nameEn = "Hammer",
            signal = SignalDirection.CALL,
            winStrengthPercent = 74,
            shortDescBn = "নিচের লম্বা উইক (লেজ) ও উপরের দিকে ছোট বডি থাকে।",
            shortDescEn = "Small body at the top with a long lower rejection wick.",
            howToReadBn = "দাম নিচে নেমে গিয়ে আবার বায়ারদের চাপে উপরে উঠেছে। সাপোর্ট জোনে এটি দারুণ রিভার্সাল সিগন্যাল।",
            howToReadEn = "Shows sellers pushed price down, then buyers strongly rejected lower levels."
        ),
        CandleGuideItem(
            id = "shooting_star",
            patternType = PatternType.SHOOTING_STAR,
            nameBn = "শুটিং স্টার (Shooting Star)",
            nameEn = "Shooting Star",
            signal = SignalDirection.PUT,
            winStrengthPercent = 73,
            shortDescBn = "উপরের লম্বা উইক (লেজ) ও নিচের দিকে ছোট বডি থাকে।",
            shortDescEn = "Small body near the bottom with a long upper rejection wick.",
            howToReadBn = "রেজিস্ট্যান্সে দাম উপরে যেতে গিয়ে সেলারদের ধাক্কায় ফিরে এসেছে—নিচে যাওয়ার সম্ভাবনা বেশি।",
            howToReadEn = "Appears at highs; shows upper rejection where sellers pushed price back down."
        ),
        CandleGuideItem(
            id = "doji",
            patternType = PatternType.DOJI,
            nameBn = "ডোজি (Doji)",
            nameEn = "Doji",
            signal = SignalDirection.WAIT,
            winStrengthPercent = 54,
            shortDescBn = "ওপেন এবং ক্লোজ প্রায় সমান, বডি খুব পাতলা দাগের মতো।",
            shortDescEn = "Open and close prices are almost identical, forming a cross shape.",
            howToReadBn = "বায়ার ও সেলার সমান অবস্থায় আছে। কনফার্মেশন ক্যান্ডেল ছাড়া সরাসরি ট্রেড নেওয়া ঝুঁকিপূর্ণ।",
            howToReadEn = "Signals market indecision; wait for the next candle confirmation before entering."
        ),
        CandleGuideItem(
            id = "bullish_marubozu",
            patternType = PatternType.BULLISH_MARUBOZU,
            nameBn = "বুলিশ মারুবোজু (Strong Green)",
            nameEn = "Bullish Marubozu",
            signal = SignalDirection.CALL,
            winStrengthPercent = 76,
            shortDescBn = "উইক প্রায় নেই, বড় ও শক্তিশালী সবুজ বডি।",
            shortDescEn = "Full green candle body with little or no wicks.",
            howToReadBn = "শক্তিশালী আপট্রেন্ড মোমেন্টাম দেখায়। রেজিস্ট্যান্স ব্রেক করলে ট্রেন্ড আরও উপরে যেতে পারে।",
            howToReadEn = "Reflects strong buyer dominance throughout the entire candle duration."
        ),
        CandleGuideItem(
            id = "bearish_marubozu",
            patternType = PatternType.BEARISH_MARUBOZU,
            nameBn = "বেয়ারিশ মারুবোজু (Strong Red)",
            nameEn = "Bearish Marubozu",
            signal = SignalDirection.PUT,
            winStrengthPercent = 75,
            shortDescBn = "উইক প্রায় নেই, বড় ও শক্তিশালী লাল বডি।",
            shortDescEn = "Full red candle body with little or no wicks.",
            howToReadBn = "তীব্র ডাউনট্রেন্ড চাপ দেখায়। সাপোর্ট ভাঙার পর সেলারদের ধারাবাহিকতা বজায় থাকতে পারে।",
            howToReadEn = "Reflects strong seller control from candle open to close."
        ),
        CandleGuideItem(
            id = "pin_bar_bull",
            patternType = PatternType.PIN_BAR_BULL,
            nameBn = "রিজেকশন পিন বার (Bullish)",
            nameEn = "Bullish Pin Bar",
            signal = SignalDirection.CALL,
            winStrengthPercent = 72,
            shortDescBn = "নিচের উইক বডির ২-৩ গুণ লম্বা, স্পষ্ট বায়ার রিজেকশন।",
            shortDescEn = "Lower wick is at least 2–3x longer than the candle body.",
            howToReadBn = "ডিমান্ড জোন বা অর্ডার ব্লকে ছুঁয়ে ফিরে গেলে পরবর্তী মুভ উপরে যাওয়ার সম্ভাবনা বেশি।",
            howToReadEn = "Signals strong price rejection from a demand zone or lower trendline."
        )
    )

    val zoneGuides: List<ZoneGuideItem> = listOf(
        ZoneGuideItem(
            id = "support",
            zoneType = ZoneType.SUPPORT,
            nameBn = "সাপোর্ট জোন (Support / Demand)",
            nameEn = "Support Zone (Demand)",
            roleBn = "যেখানে দাম বারবার নিচে নেমে আটকে যায় এবং বায়াররা আবার দাম উপরে তুলে দেয়।",
            roleEn = "A price floor where buying pressure repeatedly halts drops and sparks bounces."
        ),
        ZoneGuideItem(
            id = "resistance",
            zoneType = ZoneType.RESISTANCE,
            nameBn = "রেজিস্ট্যান্স জোন (Resistance / Supply)",
            nameEn = "Resistance Zone (Supply)",
            roleBn = "যেখানে দাম বারবার উপরে উঠে বাধা পায় এবং সেলাররা দাম নিচে নামিয়ে দেয়।",
            roleEn = "A price ceiling where selling pressure repeatedly caps rallies."
        ),
        ZoneGuideItem(
            id = "ob_bull",
            zoneType = ZoneType.ORDER_BLOCK_BULL,
            nameBn = "বুলিশ অর্ডার ব্লক (Bullish OB)",
            nameEn = "Bullish Order Block",
            roleBn = "বড় আপ-মুভের আগের শেষ লাল ক্যান্ডেলের এলাকা—এখানে বড় ইনস্টিটিউশনাল বায়ার অর্ডার থাকে।",
            roleEn = "The last bearish candle before a sharp upward displacement; acts as strong demand."
        ),
        ZoneGuideItem(
            id = "ob_bear",
            zoneType = ZoneType.ORDER_BLOCK_BEAR,
            nameBn = "বেয়ারিশ অর্ডার ব্লক (Bearish OB)",
            nameEn = "Bearish Order Block",
            roleBn = "বড় ডাউন-মুভের আগের শেষ সবুজ ক্যান্ডেলের এলাকা—দাম ফিরলে এখানে রিজেকশন হতে পারে।",
            roleEn = "The last bullish candle before a sharp drop; acts as institutional supply."
        )
    )
}
