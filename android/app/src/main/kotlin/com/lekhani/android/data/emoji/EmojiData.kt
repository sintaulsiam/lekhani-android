package com.lekhani.android.data.emoji

import android.content.Context
import com.lekhani.android.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A single emoji entry with bilingual keywords and optional skin-tone variations.
 */
data class EmojiItem(
    val emoji: String,
    val name: String,
    val keywords: List<String>,
    val skinTones: List<String> = emptyList(),
)

/**
 * A category of emojis displayed in a tab.
 */
data class EmojiCategory(
    val id: String,
    val title: String,
    val icon: String,
    val items: List<EmojiItem>,
)

/**
 * Unicode 15.1+ comprehensive emoji dataset with extensive bilingual (Bengali + English)
 * search annotations and Avro phonetic transliteration support.
 */
object EmojiData {

    @Volatile
    var categories: List<EmojiCategory> = listOf(
        // ── 1. Smileys & Emotion ─────────────────────────────────────────────
        EmojiCategory(
            id = "smileys",
            title = "হাসিমুখ ও অনুভূতি (Smileys & Emotion)",
            icon = "😀",
            items = listOf(
                EmojiItem("😀", "Grinning Face", listOf("হাসি", "খুশি", "smile", "happy", "grin")),
                EmojiItem("😃", "Grinning Face with Big Eyes", listOf("হাসি", "চোখ", "happy", "joy")),
                EmojiItem("😄", "Grinning Face with Smiling Eyes", listOf("হাসি", "আনন্দ", "smile")),
                EmojiItem("😁", "Beaming Face with Smiling Eyes", listOf("দাঁত", "হাসি", "beam", "teeth")),
                EmojiItem("😆", "Grinning Squinting Face", listOf("হাসাহাসি", "মজা", "laugh", "squint")),
                EmojiItem("😅", "Grinning Face with Sweat", listOf("ঘাম", "হাসি", "sweat", "nervous")),
                EmojiItem("🤣", "Rolling on Floor Laughing", listOf("হাসতে হাসতে শেষ", "রোলিং", "rofl", "lol")),
                EmojiItem("😂", "Face with Tears of Joy", listOf("কান্না হাসি", "আনন্দ", "tears", "joy", "cry")),
                EmojiItem("🙂", "Slightly Smiling Face", listOf("মুচকি হাসি", "শান্ত", "smile", "slight")),
                EmojiItem("🙃", "Upside-Down Face", listOf("উল্টো মুখ", "মজা", "silly", "upside down")),
                EmojiItem("🫠", "Melting Face", listOf("গলে যাওয়া", "উষ্ণ", "অস্বস্তি", "melting", "dissolve")),
                EmojiItem("😉", "Winking Face", listOf("চোখ টেপা", "ইশারা", "wink")),
                EmojiItem("😊", "Smiling Face with Smiling Eyes", listOf("লাজুক হাসি", "blush", "proud")),
                EmojiItem("😇", "Smiling Face with Halo", listOf("দেবদূত", "ফেরেশতা", "পবিত্র", "angel", "halo")),
                EmojiItem("🥰", "Smiling Face with Hearts", listOf("ভালোবাসা", "প্রেম", "love", "hearts")),
                EmojiItem("😍", "Heart Eyes", listOf("ভালোবাসা", "মুগ্ধ", "crush", "heart eyes")),
                EmojiItem("🤩", "Star-Struck", listOf("তারকা", "বিস্ময়", "star", "excited")),
                EmojiItem("😘", "Face Blowing a Kiss", listOf("চুমু", "ভালোবাসা", "kiss", "love")),
                EmojiItem("😗", "Kissing Face", listOf("চুমু", "kiss")),
                EmojiItem("😚", "Kissing Face with Closed Eyes", listOf("চুমু খাওয়া", "kiss closed eyes")),
                EmojiItem("😙", "Kissing Face with Smiling Eyes", listOf("হাসিমুখে চুমু", "kiss smile")),
                EmojiItem("🥲", "Smiling Face with Tear", listOf("কষ্টের হাসি", "কান্না হাসি", "grateful", "tear smile")),
                EmojiItem("😋", "Face Savoring Food", listOf("সুস্বাদু", "জিভ", "yum", "delicious")),
                EmojiItem("😛", "Face with Tongue", listOf("জিভ", "মজা", "tongue")),
                EmojiItem("😜", "Winking Face with Tongue", listOf("ফাজলামি", "মজা", "crazy", "wink tongue")),
                EmojiItem("🤪", "Zany Face", listOf("পাগলামি", "পাগল", "wild", "goofy")),
                EmojiItem("😝", "Squinting Face with Tongue", listOf("জিভ বের করা", "মজা", "prank")),
                EmojiItem("🤑", "Money-Mouth Face", listOf("টাকা", "ধনী", "money", "rich")),
                EmojiItem("🤗", "Hugging Face", listOf("জড়ানো", "কোলাকুলি", "hug")),
                EmojiItem("🤭", "Face with Hand Over Mouth", listOf("মুখ চাপা হাসি", "লাজুক", "giggle", "oops")),
                EmojiItem("🫢", "Face with Open Eyes and Hand Over Mouth", listOf("হতবাক", "চমক", "gasp", "shock")),
                EmojiItem("🫣", "Face with Peeking Eye", listOf("লুকিয়ে দেখা", "ভয়", "peek", "scared")),
                EmojiItem("🤫", "Shushing Face", listOf("চুপ", "শান্ত", "quiet", "shh", "secret")),
                EmojiItem("🤔", "Thinking Face", listOf("ভাবনা", "চিন্তা", "think", "ponder")),
                EmojiItem("🫡", "Saluting Face", listOf("স্যালুট", "সম্মান", "salute", "respect")),
                EmojiItem("🤐", "Zipper-Mouth Face", listOf("মুখ বন্ধ", "তালা", "zipper", "silent")),
                EmojiItem("🤨", "Face with Raised Eyebrow", listOf("সন্দেহ", "ভ্রূ", "skeptical", "eyebrow")),
                EmojiItem("😐", "Neutral Face", listOf("নিরপেক্ষ", "সাধারণ", "neutral", "meh")),
                EmojiItem("😑", "Expressionless Face", listOf("ভাবলেশহীন", "বিরক্ত", "expressionless")),
                EmojiItem("😶", "Face Without Mouth", listOf("নিঃশব্দ", "বোবা", "mute", "no mouth")),
                EmojiItem("🫥", "Dotted Line Face", listOf("অদৃশ্য", "গা ঢাকা", "invisible", "hidden")),
                EmojiItem("😏", "Smirking Face", listOf("বাঁকা হাসি", "শয়তানি", "smirk", "flirt")),
                EmojiItem("😒", "Unamused Face", listOf("বিরক্ত", "অখুশি", "bored", "unamused")),
                EmojiItem("🙄", "Face with Rolling Eyes", listOf("চোখ ঘোরানো", "ধুর", "eye roll")),
                EmojiItem("😬", "Grimacing Face", listOf("অস্বস্তি", "লজ্জা", "grimace", "awkward")),
                EmojiItem("😮‍💨", "Face Exhaling", listOf("হাঁপ ছাড়া", "স্বস্তি", "exhale", "sigh")),
                EmojiItem("🤥", "Lying Face", listOf("মিথ্যা", "নাক", "lie", "pinocchio")),
                EmojiItem("🫨", "Shaking Face", listOf("কাঁপন", "ভূমিকম্প", "shaking", "shock")),
                EmojiItem("😌", "Relieved Face", listOf("স্বস্তি", "শান্তি", "relief", "peace")),
                EmojiItem("😔", "Pensive Face", listOf("বিষণ্ণ", "হতাশ", "sad", "thoughtful")),
                EmojiItem("😪", "Sleepy Face", listOf("ঘুম", "ক্লান্ত", "sleep", "tired")),
                EmojiItem("🤤", "Drooling Face", listOf("লালা", "লোভ", "drool")),
                EmojiItem("😴", "Sleeping Face", listOf("ঘুমানো", "বিশ্রাম", "sleep", "zzz")),
                EmojiItem("😷", "Face with Medical Mask", listOf("মাস্ক", "অসুখ", "mask", "sick")),
                EmojiItem("🤒", "Face with Thermometer", listOf("জ্বর", "থার্মোমিটার", "fever", "ill")),
                EmojiItem("🤕", "Face with Head-Bandage", listOf("আঘাত", "ব্যান্ডেজ", "hurt", "injury")),
                EmojiItem("🤢", "Nauseated Face", listOf("বমি", "অসুস্থ", "vomit", "gross")),
                EmojiItem("🤮", "Face Vomiting", listOf("বমি করা", "ঘৃণা", "puke", "disgust")),
                EmojiItem("🤧", "Sneezing Face", listOf("হাঁচি", "সর্দি", "sneeze", "cold")),
                EmojiItem("🥵", "Hot Face", listOf("গরম", "ঘাম", "hot", "heat")),
                EmojiItem("🥶", "Cold Face", listOf("ঠান্ডা", "শীত", "cold", "freezing")),
                EmojiItem("🥴", "Woozy Face", listOf("মাতাল", "ঘোর", "woozy", "tipsy")),
                EmojiItem("😵", "Dizzy Face", listOf("মাথা ঘোরা", "অজ্ঞান", "dizzy")),
                EmojiItem("😵‍💫", "Face with Spiral Eyes", listOf("ঘূর্ণি চোখ", "অস্থির", "spiral eyes")),
                EmojiItem("🤯", "Exploding Head", listOf("মাথা নষ্ট", "বিস্ফোরণ", "mind blown", "shock")),
                EmojiItem("🤠", "Cowboy Hat Face", listOf("কাউবয়", "টুপি", "cowboy")),
                EmojiItem("🥳", "Partying Face", listOf("উৎসব", "পার্টি", "celebrate", "party")),
                EmojiItem("🥸", "Disguised Face", listOf("ছদ্মবেশ", "গোঁফ চশমা", "disguise", "incognito")),
                EmojiItem("😎", "Smiling Face with Sunglasses", listOf("চশমা", "স্মার্ট", "cool", "sunglasses")),
                EmojiItem("🤓", "Nerd Face", listOf("পড়ুয়া", "বুদ্ধিমান", "nerd", "geek")),
                EmojiItem("🧐", "Face with Monocle", listOf("পরীক্ষা", "বিচক্ষণ", "curious", "monocle")),
                EmojiItem("😕", "Slightly Frowning Face", listOf("মন খারাপ", "হতাশা", "frown", "sad")),
                EmojiItem("😟", "Worried Face", listOf("চিন্তিত", "উদ্বিগ্ন", "worried")),
                EmojiItem("🙁", "Frowning Face", listOf("দুঃখ", "মন খারাপ", "sad", "disappointed")),
                EmojiItem("😮", "Face with Open Mouth", listOf("হাঁ", "অবাক", "surprise", "wow")),
                EmojiItem("😯", "Hushed Face", listOf("চমকে যাওয়া", "স্তব্ধ", "shocked")),
                EmojiItem("😲", "Astonished Face", listOf("হতবাক", "বিস্মিত", "astonished")),
                EmojiItem("😳", "Flushed Face", listOf("লজ্জিত", "রক্তিম", "embarrassed", "blush")),
                EmojiItem("🥺", "Pleading Face", listOf("অনুরোধ", "মিনতি", "please", "puppy eyes")),
                EmojiItem("🥹", "Face Holding Back Tears", listOf("চোখে জল", "আবেগ", "tears", "emotional")),
                EmojiItem("😦", "Frowning Face with Open Mouth", listOf("ভয়", "আতঙ্ক", "gasp")),
                EmojiItem("😨", "Fearful Face", listOf("ভীত", "ভয়", "scared", "fear")),
                EmojiItem("😰", "Anxious Face with Sweat", listOf("উদ্বেগ", "ভয়", "anxious")),
                EmojiItem("😥", "Sad but Relieved Face", listOf("হাঁপ ছাড়া", "কষ্ট", "phew", "sweat")),
                EmojiItem("😢", "Crying Face", listOf("কান্না", "চোখের জল", "cry", "tear")),
                EmojiItem("😭", "Loudly Crying Face", listOf("উচ্চস্বরে কান্না", "হাহাকার", "sob", "bawl")),
                EmojiItem("😱", "Face Screaming in Fear", listOf("চিৎকার", "ভীত", "scream", "horror")),
                EmojiItem("😖", "Confounded Face", listOf("কষ্ট", "বিব্রত", "quiver")),
                EmojiItem("😣", "Persevering Face", listOf("সংগ্রাম", "কষ্ট", "struggle")),
                EmojiItem("😞", "Disappointed Face", listOf("হতাশ", "ব্যর্থ", "disappointed")),
                EmojiItem("😓", "Downcast Face with Sweat", listOf("ক্লান্ত", "হতাশ", "sweat", "stress")),
                EmojiItem("😩", "Weary Face", listOf("ক্লান্তি", "বিরক্ত", "tired", "weary")),
                EmojiItem("😫", "Tired Face", listOf("শ্রান্ত", "পরিশ্রান্ত", "exhausted")),
                EmojiItem("🥱", "Yawning Face", listOf("হাই", "ঘুম", "yawn", "sleepy")),
                EmojiItem("😤", "Face with Steam from Nose", listOf("জেদ", "রাগ", "proud", "triumph")),
                EmojiItem("😡", "Pouting Face", listOf("রাগ", "ক্ষোভ", "angry", "mad", "rage")),
                EmojiItem("😠", "Angry Face", listOf("ক্রুদ্ধ", "গোমড়ামুখ", "annoyed", "grumpy")),
                EmojiItem("🤬", "Face with Symbols on Mouth", listOf("গালি", "চরম রাগ", "swear", "furious")),
                EmojiItem("😈", "Smiling Face with Horns", listOf("শয়তান", "দুষ্টুমি", "devil", "evil")),
                EmojiItem("👿", "Angry Face with Horns", listOf("রাগী শয়তান", "দানব", "demon", "goblin")),
                EmojiItem("💀", "Skull", listOf("কঙ্কাল", "মাথার খুলি", "মৃত্যু", "dead", "skull")),
                EmojiItem("☠️", "Skull and Crossbones", listOf("বিপদ", "বিষ", "danger", "poison")),
                EmojiItem("💩", "Pile of Poo", listOf("মল", "পুপ", "poop", "crappy")),
                EmojiItem("🤡", "Clown Face", listOf("জোকার", "বিদূষক", "clown", "joker")),
                EmojiItem("👹", "Ogre", listOf("দানব", "monster", "ogre")),
                EmojiItem("👺", "Goblin", listOf("শয়তান মুখ", "goblin")),
                EmojiItem("👻", "Ghost", listOf("ভূত", "প্রেতাত্মা", "ghost", "spooky")),
                EmojiItem("👽", "Alien", listOf("ভিনগ্রহের প্রাণী", "এলিয়েন", "ufo", "space")),
                EmojiItem("👾", "Alien Monster", listOf("ভিডিও গেম", "দানব", "game", "retro")),
                EmojiItem("🤖", "Robot", listOf("রোবট", "যন্ত্রমানব", "bot", "android")),
            )
        ),

        // ── 2. People & Gestures ─────────────────────────────────────────────
        EmojiCategory(
            id = "people",
            title = "মানুষ ও অঙ্গভঙ্গি (People & Gestures)",
            icon = "👋",
            items = listOf(
                EmojiItem("👋", "Waving Hand", listOf("হাত নাড়া", "বিদায়", "হ্যালো", "wave", "hello", "bye"),
                    listOf("👋🏻", "👋🏼", "👋🏽", "👋🏾", "👋🏿")),
                EmojiItem("🤚", "Raised Back of Hand", listOf("পেছনের হাত", "raised back"),
                    listOf("🤚🏻", "🤚🏼", "🤚🏽", "🤚🏾", "🤚🏿")),
                EmojiItem("🖐️", "Hand with Fingers Splayed", listOf("খোলা হাত", "splayed hand"),
                    listOf("🖐🏻", "🖐🏼", "🖐🏽", "🖐🏾", "🖐🏿")),
                EmojiItem("✋", "Raised Hand", listOf("হাত তোলা", "থামুন", "stop", "high five"),
                    listOf("✋🏻", "✋🏼", "✋🏽", "✋🏾", "✋🏿")),
                EmojiItem("🖖", "Vulcan Salute", listOf("অভিবাদন", "স্যালুট", "spock", "star trek"),
                    listOf("🖖🏻", "🖖🏼", "🖖🏽", "🖖🏾", "🖖🏿")),
                EmojiItem("🫱", "Rightwards Hand", listOf("ডান হাত", "hand right"),
                    listOf("🫱🏻", "🫱🏼", "🫱🏽", "🫱🏾", "🫱🏿")),
                EmojiItem("🫲", "Leftwards Hand", listOf("বাম হাত", "hand left"),
                    listOf("🫲🏻", "🫲🏼", "🫲🏽", "🫲🏾", "🫲🏿")),
                EmojiItem("🫳", "Palm Down Hand", listOf("হাত নিচে", "drop"),
                    listOf("🫳🏻", "🫳🏼", "🫳🏽", "🫳🏾", "🫳🏿")),
                EmojiItem("🫴", "Palm Up Hand", listOf("হাত উপরে", "offer"),
                    listOf("🫴🏻", "🫴🏼", "🫴🏽", "🫴🏾", "🫴🏿")),
                EmojiItem("👌", "OK Hand", listOf("ঠিক আছে", "চমৎকার", "ok", "perfect", "good"),
                    listOf("👌🏻", "👌🏼", "👌🏽", "👌🏾", "👌🏿")),
                EmojiItem("🤌", "Pinched Fingers", listOf("ইতালিয়ান", "কী চাও", "pinched", "question"),
                    listOf("🤌🏻", "🤌🏼", "🤌🏽", "🤌🏾", "🤌🏿")),
                EmojiItem("🤏", "Pinching Hand", listOf("একটুখানি", "সামান্য", "small", "tiny"),
                    listOf("🤏🏻", "🤏🏼", "🤏🏽", "🤏🏾", "🤏🏿")),
                EmojiItem("✌️", "Victory Hand", listOf("জয়", "শান্তি", "peace", "victory", "two"),
                    listOf("✌🏻", "✌🏼", "✌🏽", "✌🏾", "✌🏿")),
                EmojiItem("🤞", "Crossed Fingers", listOf("শুভকামনা", "আশা", "luck", "hope"),
                    listOf("🤞🏻", "🤞🏼", "🤞🏽", "🤞🏾", "🤞🏿")),
                EmojiItem("🫰", "Hand with Index Finger and Thumb Crossed", listOf("ভালোবাসা", "কোরিয়ান হার্ট", "money", "heart"),
                    listOf("🫰🏻", "🫰🏼", "🫰🏽", "🫰🏾", "🫰🏿")),
                EmojiItem("🤟", "Love-You Gesture", listOf("ভালোবাসি", "আই লাভ ইউ", "ily", "rock on"),
                    listOf("🤟🏻", "🤟🏼", "🤟🏽", "🤟🏾", "🤟🏿")),
                EmojiItem("🤘", "Sign of the Horns", listOf("রক", "সংগীত", "metal", "horns"),
                    listOf("🤘🏻", "🤘🏼", "🤘🏽", "🤘🏾", "🤘🏿")),
                EmojiItem("🤙", "Call Me Hand", listOf("ফোন করো", "কল", "call me", "shaka"),
                    listOf("🤙🏻", "🤙🏼", "🤙🏽", "🤙🏾", "🤙🏿")),
                EmojiItem("👈", "Backhand Index Pointing Left", listOf("বাম", "দিকে", "left", "point"),
                    listOf("👈🏻", "👈🏼", "👈🏽", "👈🏾", "👈🏿")),
                EmojiItem("👉", "Backhand Index Pointing Right", listOf("ডান", "দিকে", "right", "point"),
                    listOf("👉🏻", "👉🏼", "👉🏽", "👉🏾", "👉🏿")),
                EmojiItem("👆", "Backhand Index Pointing Up", listOf("উপরে", "উপর", "up", "look"),
                    listOf("👆🏻", "👆🏼", "👆🏽", "👆🏾", "👆🏿")),
                EmojiItem("🖕", "Middle Finger", listOf("মধ্যমা", "finger"),
                    listOf("🖕🏻", "🖕🏼", "🖕🏽", "🖕🏾", "🖕🏿")),
                EmojiItem("👇", "Backhand Index Pointing Down", listOf("নিচে", "তল", "down", "below"),
                    listOf("👇🏻", "👇🏼", "👇🏽", "👇🏾", "👇🏿")),
                EmojiItem("☝️", "Index Pointing Up", listOf("এক", "আঙুল", "one", "pointing up"),
                    listOf("☝🏻", "☝🏼", "☝🏽", "☝🏾", "☝🏿")),
                EmojiItem("🫵", "Index Pointing at the Viewer", listOf("আপনি", "তুমি", "you", "point"),
                    listOf("🫵🏻", "🫵🏼", "🫵🏽", "🫵🏾", "🫵🏿")),
                EmojiItem("👍", "Thumbs Up", listOf("পছন্দ", "সাবাশ", "ভালো", "like", "approve", "yes", "good"),
                    listOf("👍🏻", "👍🏼", "👍🏽", "👍🏾", "👍🏿")),
                EmojiItem("👎", "Thumbs Down", listOf("অপছন্দ", "খারাপ", "dislike", "bad", "no"),
                    listOf("👎🏻", "👎🏼", "👎🏽", "👎🏾", "👎🏿")),
                EmojiItem("✊", "Raised Fist", listOf("মুষ্টি", "প্রতিবাদ", "fist", "power"),
                    listOf("✊🏻", "✊🏼", "✊🏽", "✊🏾", "✊🏿")),
                EmojiItem("👊", "Oncoming Fist", listOf("ঘুসি", "মুষ্টিযুদ্ধ", "punch", "bump"),
                    listOf("👊🏻", "👊🏼", "👊🏽", "👊🏾", "👊🏿")),
                EmojiItem("🤛", "Left-Facing Fist", listOf("বাম ঘুসি", "bump"),
                    listOf("🤛🏻", "🤛🏼", "🤛🏽", "🤛🏾", "🤛🏿")),
                EmojiItem("🤜", "Right-Facing Fist", listOf("ডান ঘুসি", "bump"),
                    listOf("🤜🏻", "🤜🏼", "🤜🏽", "🤜🏾", "🤜🏿")),
                EmojiItem("👏", "Clapping Hands", listOf("তালি", "অভিনন্দন", "applause", "bravo", "clap"),
                    listOf("👏🏻", "👏🏼", "👏🏽", "👏🏾", "👏🏿")),
                EmojiItem("🙌", "Raising Hands", listOf("উদযাপন", "হাত তোলা", "celebrate", "hooray"),
                    listOf("🙌🏻", "🙌🏼", "🙌🏽", "🙌🏾", "🙌🏿")),
                EmojiItem("🫶", "Heart Hands", listOf("ভালোবাসার হাত", "হৃদয়", "heart hands", "love"),
                    listOf("🫶🏻", "🫶🏼", "🫶🏽", "🫶🏾", "🫶🏿")),
                EmojiItem("👐", "Open Hands", listOf("খোলা হাত", "আলিঙ্গন", "open hands"),
                    listOf("👐🏻", "👐🏼", "👐🏽", "👐🏾", "👐🏿")),
                EmojiItem("🤲", "Palms Up Together", listOf("দোয়া", "প্রার্থনা", "pray", "dua"),
                    listOf("🤲🏻", "🤲🏼", "🤲🏽", "🤲🏾", "🤲🏿")),
                EmojiItem("🤝", "Handshake", listOf("করমর্দন", "চুক্তি", "হ্যান্ডশেক", "deal", "shake")),
                EmojiItem("🙏", "Folded Hands", listOf("নমস্কার", "ধন্যবাদ", "দোয়া", "প্রার্থনা", "thank you", "pray", "namaste"),
                    listOf("🙏🏻", "🙏🏼", "🙏🏽", "🙏🏾", "🙏🏿")),
                EmojiItem("✍️", "Writing Hand", listOf("লেখা", "কলম", "write", "author"),
                    listOf("✍🏻", "✍🏼", "✍🏽", "✍🏾", "✍🏿")),
                EmojiItem("💅", "Nail Polish", listOf("নেলপলিশ", "সৌন্দর্য", "manicure", "sassy"),
                    listOf("💅🏻", "💅🏼", "💅🏽", "💅🏾", "💅🏿")),
                EmojiItem("🤳", "Selfie", listOf("সেলফি", "ছবি", "camera", "phone"),
                    listOf("🤳🏻", "🤳🏼", "🤳🏽", "🤳🏾", "🤳🏿")),
                EmojiItem("💪", "Flexed Biceps", listOf("শক্তি", "পেশী", "strong", "muscle", "workout"),
                    listOf("💪🏻", "💪🏼", "💪🏽", "💪🏾", "💪🏿")),
                EmojiItem("🦾", "Mechanical Arm", listOf("রোবট হাত", "prosthetic")),
                EmojiItem("🦿", "Mechanical Leg", listOf("রোবট পা", "prosthetic leg")),
                EmojiItem("🦵", "Leg", listOf("পা", "leg", "kick"),
                    listOf("🦵🏻", "🦵🏼", "🦵🏽", "🦵🏾", "🦵🏿")),
                EmojiItem("🦶", "Foot", listOf("পায়ের পাতা", "foot"),
                    listOf("🦶🏻", "🦶🏼", "🦶🏽", "🦶🏾", "🦶🏿")),
                EmojiItem("👂", "Ear", listOf("কান", "শোনা", "ear", "listen"),
                    listOf("👂🏻", "👂🏼", "👂🏽", "👂🏾", "👂🏿")),
                EmojiItem("👃", "Nose", listOf("নাক", "ঘ্রাণ", "nose", "smell"),
                    listOf("👃🏻", "👃🏼", "👃🏽", "👃🏾", "👃🏿")),
                EmojiItem("🧠", "Brain", listOf("মস্তিষ্ক", "বুদ্ধি", "brain", "mind", "smart")),
                EmojiItem("🫀", "Anatomical Heart", listOf("হৃৎপিণ্ড", "অঙ্গ", "cardiology")),
                EmojiItem("🫁", "Lungs", listOf("ফুসফুস", "শ্বাস", "lungs", "breath")),
                EmojiItem("🦷", "Tooth", listOf("দাঁত", "tooth", "dentist")),
                EmojiItem("🦴", "Bone", listOf("হাড়", "bone")),
                EmojiItem("👀", "Eyes", listOf("চোখ", "দৃষ্টি", "look", "see", "watch")),
                EmojiItem("👁️", "Eye", listOf("এক চোখ", "দেখা", "view")),
                EmojiItem("👅", "Tongue", listOf("জিহ্বা", "জিভ", "taste")),
                EmojiItem("👄", "Mouth", listOf("ঠোঁট", "মুখ", "lips", "kiss")),
                EmojiItem("🫂", "People Hugging", listOf("আলিঙ্গন", "কোলাকুলি", "hug", "comfort")),
                EmojiItem("👶", "Baby", listOf("শিশু", "বাচ্চা", "baby", "infant"),
                    listOf("👶🏻", "👶🏼", "👶🏽", "👶🏾", "👶🏿")),
                EmojiItem("🧒", "Child", listOf("সন্তান", "শিশু", "child", "kid"),
                    listOf("🧒🏻", "🧒🏼", "🧒🏽", "🧒🏾", "🧒🏿")),
                EmojiItem("👦", "Boy", listOf("ছেলে", "বালক", "boy"),
                    listOf("👦🏻", "👦🏼", "👦🏽", "👦🏾", "👦🏿")),
                EmojiItem("👧", "Girl", listOf("মেয়ে", "বালিকা", "girl"),
                    listOf("👧🏻", "👧🏼", "👧🏽", "👧🏾", "👧🏿")),
                EmojiItem("🧑", "Person", listOf("ব্যক্তি", "মানুষ", "person"),
                    listOf("🧑🏻", "🧑🏼", "🧑🏽", "🧑🏾", "🧑🏿")),
                EmojiItem("👱", "Person: Blond Hair", listOf("স্বর্ণকেশী", "blond")),
                EmojiItem("👨", "Man", listOf("পুরুষ", "লোক", "man"),
                    listOf("👨🏻", "👨🏼", "👨🏽", "👨🏾", "👨🏿")),
                EmojiItem("🧔", "Person: Beard", listOf("দাড়ি", "beard")),
                EmojiItem("👩", "Woman", listOf("মহিলা", "নারী", "woman"),
                    listOf("👩🏻", "👩🏼", "👩🏽", "👩🏾", "👩🏿")),
                EmojiItem("🧓", "Older Person", listOf("বয়োজ্যেষ্ঠ", "বৃদ্ধ", "older person")),
                EmojiItem("👴", "Old Man", listOf("দাদা", "বৃদ্ধ পুরুষ", "old man")),
                EmojiItem("👵", "Old Woman", listOf("দাদি", "নানি", "বৃদ্ধা", "old woman")),
                EmojiItem("🙍", "Person Frowning", listOf("বিষণ্ণ", "frown")),
                EmojiItem("🙎", "Person Pouting", listOf("অভিমানী", "pout")),
                EmojiItem("🙅", "Person Gesturing No", listOf("না", "নিষেধ", "no")),
                EmojiItem("🙆", "Person Gesturing OK", listOf("হ্যাঁ", "সম্মতি", "ok")),
                EmojiItem("💁", "Person Tipping Hand", listOf("সাহায্য", "তথ্য", "help")),
                EmojiItem("🙋", "Person Raising Hand", listOf("হাত তোলা", "প্রশ্ন", "raise hand")),
                EmojiItem("🧏", "Deaf Person", listOf("বধির", "deaf")),
                EmojiItem("🙇", "Person Bowing", listOf("নম্র", "ক্ষমা", "bow")),
                EmojiItem("🤦", "Person Facepalming", listOf("হায়রে", "ধুর", "facepalm", "disbelief")),
                EmojiItem("🤷", "Person Shrugging", listOf("জানি না", "কী আর করা", "shrug", "doubt")),
                EmojiItem("🧑‍⚕️", "Health Worker", listOf("ডাক্তার", "নার্স", "doctor", "nurse")),
                EmojiItem("🧑‍🎓", "Student", listOf("শিক্ষার্থী", "ছাত্র", "student")),
                EmojiItem("🧑‍🏫", "Teacher", listOf("শিক্ষক", "উস্তাদ", "teacher")),
                EmojiItem("🧑‍⚖️", "Judge", listOf("বিচারক", "আইন", "judge")),
                EmojiItem("🧑‍🌾", "Farmer", listOf("কৃষক", "চাষী", "farmer")),
                EmojiItem("🧑‍🍳", "Cook", listOf("বাবুর্চি", "শেফ", "cook", "chef")),
                EmojiItem("🧑‍🔧", "Mechanic", listOf("মেকানিক", "মিস্ত্রি", "mechanic")),
                EmojiItem("🧑‍🏭", "Factory Worker", listOf("শ্রমিক", "কারখানা", "factory worker")),
                EmojiItem("🧑‍💼", "Office Worker", listOf("চাকরিজীবী", "অফিস", "office")),
                EmojiItem("🧑‍🔬", "Scientist", listOf("বিজ্ঞানী", "scientist")),
                EmojiItem("🧑‍💻", "Technologist", listOf("প্রোগ্রামার", "কোডার", "developer", "coder")),
                EmojiItem("🧑‍🎤", "Singer", listOf("শিল্পী", "গায়ক", "singer")),
                EmojiItem("🧑‍🎨", "Artist", listOf("শিল্পী", "চিত্রশিল্পী", "artist")),
                EmojiItem("🧑‍✈️", "Pilot", listOf("পাইলট", "বিমানচালক", "pilot")),
                EmojiItem("🧑‍🚀", "Astronaut", listOf("নভোচারী", "astronaut")),
                EmojiItem("🧑‍🚒", "Firefighter", listOf("দমকলকর্মী", "firefighter")),
                EmojiItem("👮", "Police Officer", listOf("পুলিশ", "আইনশৃঙ্খলা", "police")),
                EmojiItem("🕵️", "Detective", listOf("গোয়েন্দা", "detective")),
                EmojiItem("💂", "Guard", listOf("প্রহরী", "গার্ড", "guard")),
                EmojiItem("🥷", "Ninja", listOf("নিনজা", "ninja")),
                EmojiItem("👷", "Construction Worker", listOf("নির্মাণ শ্রমিক", "worker")),
                EmojiItem("🫅", "Person with Crown", listOf("রাজা", "মুকুট", "royal")),
                EmojiItem("🤴", "Prince", listOf("রাজপুত্র", "prince")),
                EmojiItem("👸", "Princess", listOf("রাজকন্যা", "princess")),
                EmojiItem("👳", "Person Wearing Turban", listOf("পাগড়ি", "turban")),
                EmojiItem("🧕", "Woman with Headscarf", listOf("হিজাব", "ওড়না", "hijab")),
                EmojiItem("🤵", "Person in Tuxedo", listOf("বর", "স্যুট", "groom")),
                EmojiItem("👰", "Person with Veil", listOf("কনে", "বধু", "bride")),
                EmojiItem("🤰", "Pregnant Woman", listOf("গর্ভবতী", "মা", "pregnant")),
                EmojiItem("🤱", "Breast-Feeding", listOf("দুধ পান", "মা শিশু", "feeding")),
                EmojiItem("👼", "Baby Angel", listOf("শিশু দেবদূত", "angel")),
                EmojiItem("🎅", "Santa Claus", listOf("সান্তা ক্লজ", "santa")),
                EmojiItem("🤶", "Mrs. Claus", listOf("মিসেস ক্লজ", "claus")),
                EmojiItem("🦸", "Superhero", listOf("সুপারহিরো", "বীর", "hero")),
                EmojiItem("🦹", "Supervillain", listOf("ভিলেন", "দুষ্টু", "villain")),
                EmojiItem("🧙", "Mage", listOf("জাদুকর", "wizard")),
                EmojiItem("🧚", "Fairy", listOf("পরী", "fairy")),
                EmojiItem("🧛", "Vampire", listOf("ভ্যাম্পায়ার", "vampire")),
                EmojiItem("🧜", "Merperson", listOf("মৎস্যকন্যা", "mermaid")),
                EmojiItem("🧝", "Elf", listOf("এলফ", "elf")),
                EmojiItem("🧞", "Genie", listOf("জ্বীন", "আলাদিন", "genie")),
                EmojiItem("🧟", "Zombie", listOf("জোম্বি", "zombie")),
                EmojiItem("🚶", "Person Walking", listOf("হাঁটা", "পথচারী", "walk")),
                EmojiItem("🧍", "Person Standing", listOf("দাঁড়িয়ে থাকা", "stand")),
                EmojiItem("🧎", "Person Kneeling", listOf("হাঁটু গেড়ে বসা", "kneel")),
                EmojiItem("🏃", "Person Running", listOf("দৌড়ানো", "দ্রুত", "run")),
                EmojiItem("💃", "Woman Dancing", listOf("নাচ", "নৃত্য", "dance")),
                EmojiItem("🕺", "Man Dancing", listOf("নাচ", "disco")),
                EmojiItem("🕴️", "Person in Suit Levitating", listOf("স্যুট", "levitate")),
                EmojiItem("🧗", "Person Climbing", listOf("পাহাড় চড়া", "climb")),
                EmojiItem("🏇", "Horse Racing", listOf("ঘোড়াদৌড়", "horse race")),
                EmojiItem("⛷️", "Skier", listOf("বরফে চলা", "ski")),
                EmojiItem("🏂", "Snowboarder", listOf("স্নোবোর্ড", "snowboard")),
                EmojiItem("🏌️", "Person Golfing", listOf("গলফ", "golf")),
                EmojiItem("🏄", "Person Surfing", listOf("সার্ফিং", "surf")),
                EmojiItem("🚣", "Person Rowing Boat", listOf("নৌকা বাওয়া", "rowing")),
                EmojiItem("🏊", "Person Swimming", listOf("সাঁতার", "swim")),
                EmojiItem("⛹️", "Person Bouncing Ball", listOf("বাস্কেটবল", "ball")),
                EmojiItem("🏋️", "Person Lifting Weights", listOf("ভারোত্তোলন", "জিম", "gym", "weights")),
                EmojiItem("🚴", "Person Biking", listOf("সাইকেল চালানো", "cycle")),
                EmojiItem("🚵", "Person Mountain Biking", listOf("পাহাড়ি সাইকেল", "mountain bike")),
                EmojiItem("🤸", "Person Cartwheeling", listOf("ডিগবাজি", "cartwheel")),
                EmojiItem("🤼", "People Wrestling", listOf("কুস্তি", "wrestling")),
                EmojiItem("🤽", "Person Playing Water Polo", listOf("ওয়াটার পোলো", "water polo")),
                EmojiItem("🤾", "Person Playing Handball", listOf("হ্যান্ডবল", "handball")),
                EmojiItem("🤹", "Person Juggling", listOf("জাদুকরী খেলা", "juggle")),
                EmojiItem("🧘", "Person in Lotus Position", listOf("যোগব্যায়াম", "ধ্যান", "yoga", "meditate")),
                EmojiItem("🛀", "Person Taking Bath", listOf("গোসল", "bath")),
                EmojiItem("🛌", "Person in Bed", listOf("বিছানায় ঘুমানো", "bed", "sleep")),
            )
        ),

        // ── 3. Animals & Nature ──────────────────────────────────────────────
        EmojiCategory(
            id = "nature",
            title = "প্রাণী ও প্রকৃতি (Animals & Nature)",
            icon = "🌿",
            items = listOf(
                EmojiItem("🐯", "Tiger Face", listOf("বাঘ", "রয়েল বেঙ্গল টাইগার", "tiger", "stripes")),
                EmojiItem("🐅", "Tiger", listOf("বাঘ", "সুন্দরবন", "bengal tiger")),
                EmojiItem("🦁", "Lion", listOf("সিংহ", "পশুর রাজা", "lion", "king")),
                EmojiItem("🐆", "Leopard", listOf("চিতাবাঘ", "leopard")),
                EmojiItem("🐱", "Cat Face", listOf("বিড়াল মুখ", "cat face")),
                EmojiItem("🐈", "Cat", listOf("বিড়াল", "বিলাই", "cat", "meow", "kitten")),
                EmojiItem("🐈‍⬛", "Black Cat", listOf("কালো বিড়াল", "black cat")),
                EmojiItem("🐶", "Dog Face", listOf("কুকুর মুখ", "dog face")),
                EmojiItem("🐕", "Dog", listOf("কুকুর", "সারমেয়", "dog", "puppy", "bark")),
                EmojiItem("🦮", "Guide Dog", listOf("সহায়তাকারী কুকুর", "guide dog")),
                EmojiItem("🐕‍🦺", "Service Dog", listOf("সেবা কুকুর", "service dog")),
                EmojiItem("🐩", "Poodle", listOf("পুডল কুকুর", "poodle")),
                EmojiItem("🐺", "Wolf", listOf("নেকড়ে", "নেকড়ে বাঘ", "wolf")),
                EmojiItem("🦊", "Fox", listOf("শিয়াল", "ধূর্ত", "fox")),
                EmojiItem("🦝", "Raccoon", listOf("র্যাকুন", "raccoon")),
                EmojiItem("🐻", "Bear", listOf("ভাল্লুক", "ভল্লুক", "bear")),
                EmojiItem("🐼", "Panda", listOf("পান্ডা", "বাঁশ", "panda")),
                EmojiItem("🦭", "Seal", listOf("সিল মাছ", "seal")),
                EmojiItem("🐨", "Koala", listOf("কোয়ালা", "koala")),
                EmojiItem("🐵", "Monkey Face", listOf("বানর মুখ", "monkey face")),
                EmojiItem("🐒", "Monkey", listOf("বানর", "বান্দর", "monkey")),
                EmojiItem("🦍", "Gorilla", listOf("গরিলা", "gorilla")),
                EmojiItem("🦧", "Orangutan", listOf("ওরাংওটাং", "orangutan")),
                EmojiItem("🐎", "Horse", listOf("ঘোড়া", "অশ্ব", "horse", "fast")),
                EmojiItem("🦄", "Unicorn", listOf("ইউনিকর্ন", "কাল্পনিক", "magic")),
                EmojiItem("🦓", "Zebra", listOf("জেব্রা", "ডোরাকাটা", "safari")),
                EmojiItem("🦌", "Deer", listOf("হরিণ", "মৃগ", "deer", "antler")),
                EmojiItem("🦬", "Bison", listOf("বাইসন", "বনগরু", "bison")),
                EmojiItem("🐮", "Cow Face", listOf("গরু", "গাভী", "cow", "moo")),
                EmojiItem("🐂", "Ox", listOf("ষাঁড়", "বলদ", "ox", "bull")),
                EmojiItem("🐃", "Water Buffalo", listOf("মহিষ", "buffalo")),
                EmojiItem("🐄", "Cow", listOf("গরু", "দুধ", "dairy")),
                EmojiItem("🐷", "Pig Face", listOf("শূকর", "pig")),
                EmojiItem("🐗", "Boar", listOf("বুনো শূকর", "wild boar")),
                EmojiItem("🐏", "Ram", listOf("ভেড়া", "দুম্বা", "sheep")),
                EmojiItem("🐑", "Ewe", listOf("ভেড়া", "পশম", "wool")),
                EmojiItem("🐐", "Goat", listOf("ছাগল", "খাসি", "goat")),
                EmojiItem("🐪", "Camel", listOf("উট", "মরুভূমি", "desert")),
                EmojiItem("🐫", "Two-Hump Camel", listOf("দুই কুঁজ উট", "camel")),
                EmojiItem("🦙", "Llama", listOf("লামা", "llama")),
                EmojiItem("🦒", "Giraffe", listOf("জিরাফ", "লম্বা গলা", "giraffe")),
                EmojiItem("🐘", "Elephant", listOf("হাতি", "গজ", "elephant", "trunk")),
                EmojiItem("🦣", "Mammoth", listOf("ম্যামথ", "mammoth")),
                EmojiItem("🦏", "Rhinoceros", listOf("গণ্ডার", "খড়্গ", "rhino")),
                EmojiItem("🦛", "Hippopotamus", listOf("জলহস্তী", "hippo")),
                EmojiItem("🐁", "Mouse", listOf("ইঁদুর", "mouse")),
                EmojiItem("🐀", "Rat", listOf("ধাড়ি ইঁদুর", "rat")),
                EmojiItem("🐇", "Rabbit", listOf("খরগোশ", "bunny")),
                EmojiItem("🐿️", "Chipmunk", listOf("কাঠবিড়ালি", "squirrel")),
                EmojiItem("🦔", "Hedgehog", listOf("শজারু", "hedgehog")),
                EmojiItem("🦇", "Bat", listOf("বাদুড়", "রাত", "bat")),
                EmojiItem("🦅", "Eagle", listOf("ঈগল", "শিকারি পাখি", "eagle")),
                EmojiItem("🦆", "Duck", listOf("হাঁস", "পাতিহাঁস", "duck")),
                EmojiItem("🦢", "Swan", listOf("রাজহাঁস", "swan")),
                EmojiItem("🦉", "Owl", listOf("পেঁচা", "রাতকানা", "owl", "wisdom")),
                EmojiItem("🦩", "Flamingo", listOf("ফ্লেমিঙ্গো", "গোলাপি পাখি", "flamingo")),
                EmojiItem("🦚", "Peacock", listOf("ময়ূর", "পেখম", "peacock")),
                EmojiItem("🦜", "Parrot", listOf("টিয়া পাখি", "তোতা", "parrot")),
                EmojiItem("🕊️", "Dove", listOf("ঘুঘু", "পায়রা", "শান্তি", "dove", "peace")),
                EmojiItem("🐦", "Bird", listOf("পাখি", "পক্ষী", "bird")),
                EmojiItem("🐧", "Penguin", listOf("পেঙ্গুইন", "বরফ পাখি", "penguin")),
                EmojiItem("🐔", "Chicken", listOf("মুরগি", "chicken")),
                EmojiItem("🐓", "Rooster", listOf("মোরগ", "ডাকা", "rooster")),
                EmojiItem("🐣", "Hatching Chick", listOf("ডিম ফোটা বাচ্চা", "chick")),
                EmojiItem("🐤", "Baby Chick", listOf("মুরগির ছানা", "baby chick")),
                EmojiItem("🐸", "Frog", listOf("ব্যাঙ", "কুনোব্যাঙ", "frog")),
                EmojiItem("🐊", "Crocodile", listOf("কুমির", "নদী", "alligator")),
                EmojiItem("🐢", "Turtle", listOf("কচ্ছপ", "কাছিম", "tortoise", "slow")),
                EmojiItem("🦎", "Lizard", listOf("টিকটিকি", "গিরগিটি", "lizard")),
                EmojiItem("🐍", "Snake", listOf("সাপ", "নাগ", "serpent", "poison")),
                EmojiItem("🐲", "Dragon Face", listOf("ড্রাগন", "dragon")),
                EmojiItem("🦕", "Sauropod", listOf("ডাইনোসর", "dinosaur")),
                EmojiItem("🦖", "T-Rex", listOf("টি-রেক্স", "trex")),
                EmojiItem("🐳", "Spouting Whale", listOf("তিমি", "whale")),
                EmojiItem("🐋", "Whale", listOf("নীল তিমি", "blue whale")),
                EmojiItem("🐬", "Dolphin", listOf("ডলফিন", "শুশুক", "dolphin", "sea")),
                EmojiItem("🐟", "Fish", listOf("মাছ", "মৎস্য", "ইলিশ", "fish")),
                EmojiItem("🐠", "Tropical Fish", listOf("রঙিন মাছ", "aquarium")),
                EmojiItem("🐡", "Blowfish", listOf("পটকা মাছ", "blowfish")),
                EmojiItem("🦈", "Shark", listOf("হাঙ্গর", "shark")),
                EmojiItem("🐙", "Octopus", listOf("অক্টোপাস", "tentacles")),
                EmojiItem("🐚", "Spiral Shell", listOf("শঙ্খ", "ঝিনুক", "shell")),
                EmojiItem("🪸", "Coral", listOf("প্রবাল", "coral")),
                EmojiItem("🐌", "Snail", listOf("শামুক", "snail")),
                EmojiItem("🦋", "Butterfly", listOf("প্রজাপতি", "butterfly", "wings")),
                EmojiItem("🐛", "Bug", listOf("কীটপতঙ্গ", "শুঁয়োপোকা", "caterpillar")),
                EmojiItem("🐜", "Ant", listOf("পিঁপড়া", "ant")),
                EmojiItem("🐝", "Honeybee", listOf("মৌমাছি", "মধু", "bee", "honey")),
                EmojiItem("🪲", "Beetle", listOf("গুবরে পোকা", "beetle")),
                EmojiItem("🐞", "Lady Beetle", listOf("লেডিবাগ", "পোকা", "ladybug")),
                EmojiItem("🦗", "Cricket Insect", listOf("ঝিঁঝিঁ পোকা", "cricket insect")),
                EmojiItem("🕷️", "Spider", listOf("মাকড়সা", "spider")),
                EmojiItem("🕸️", "Spider Web", listOf("মাকড়সার জাল", "spider web")),
                EmojiItem("🦂", "Scorpion", listOf("কাঁকড়াবিছে", "বিছা", "scorpion")),
                EmojiItem("🦟", "Mosquito", listOf("মশা", "ডেঙ্গু", "mosquito", "dengue")),
                EmojiItem("🪰", "Fly", listOf("মাছি", "fly")),
                EmojiItem("🪱", "Worm", listOf("কেঁচো", "worm")),
                EmojiItem("🦀", "Crab", listOf("কাঁকড়া", "crab")),
                EmojiItem("🦞", "Lobster", listOf("গলদা চিংড়ি", "lobster")),
                EmojiItem("🦐", "Shrimp", listOf("চিংড়ি", "বাগদা", "shrimp", "prawn")),
                EmojiItem("🦑", "Squid", listOf("স্কুইড", "squid")),
                EmojiItem("🌸", "Cherry Blossom", listOf("ফুল", "চেরি", "flower", "blossom")),
                EmojiItem("💮", "White Flower", listOf("সাদা ফুল", "white flower")),
                EmojiItem("🏵️", "Rosette", listOf("ফুলের মালা", "rosette")),
                EmojiItem("🌹", "Rose", listOf("গোলাপ", "প্রেম", "rose", "red")),
                EmojiItem("🥀", "Wilted Flower", listOf("শুকনো ফুল", "wilted")),
                EmojiItem("🌺", "Hibiscus", listOf("জবা", "ফুল", "hibiscus")),
                EmojiItem("🌻", "Sunflower", listOf("সূর্যমুখী", "sunflower")),
                EmojiItem("🌼", "Blossom", listOf("হলুদ ফুল", "daisy")),
                EmojiItem("🌷", "Tulip", listOf("টিউলিপ", "tulip")),
                EmojiItem("🌱", "Seedling", listOf("চারাগাছ", "অঙ্কুর", "sprout", "grow")),
                EmojiItem("🪴", "Potted Plant", listOf("টবের গাছ", "potted plant")),
                EmojiItem("🌲", "Evergreen Tree", listOf("গাছ", "পাইন", "tree", "forest")),
                EmojiItem("🌳", "Deciduous Tree", listOf("বটগাছ", "গাছ", "tree", "nature")),
                EmojiItem("🌴", "Palm Tree", listOf("তালগাছ", "নারকেল গাছ", "palm", "beach")),
                EmojiItem("🌵", "Cactus", listOf("ক্যাকটাস", "মরুভূমি", "cactus")),
                EmojiItem("🌾", "Sheaf of Rice", listOf("ধান", "শস্য", "rice", "paddy", "crop")),
                EmojiItem("🌿", "Herb", listOf("ভেষজ", "পাতা", "herb", "leaf")),
                EmojiItem("☘️", "Shamrock", listOf("তিন পাতা", "shamrock")),
                EmojiItem("🍀", "Four Leaf Clover", listOf("ভাগ্য", "চার পাতা", "lucky", "clover")),
                EmojiItem("🍁", "Maple Leaf", listOf("পাতা", "হেমন্ত", "autumn", "leaf")),
                EmojiItem("🍂", "Fallen Leaf", listOf("ঝরা পাতা", "fallen leaf")),
                EmojiItem("🍃", "Leaf Fluttering in Wind", listOf("বাতাসে পাতা", "wind", "breeze")),
                EmojiItem("🍄", "Mushroom", listOf("মাশরুম", "ছত্রাক", "mushroom")),
                EmojiItem("☀️", "Sun", listOf("সূর্য", "রোদ", "sun", "sunny", "bright")),
                EmojiItem("🌝", "Full Moon Face", listOf("পূর্ণিমা চাঁদ", "full moon")),
                EmojiItem("🌞", "Sun with Face", listOf("হাসিমুখ সূর্য", "sun face")),
                EmojiItem("⭐", "Star", listOf("তারা", "নক্ষত্র", "star", "shine")),
                EmojiItem("🌟", "Glowing Star", listOf("উজ্জ্বল তারা", "glowing star")),
                EmojiItem("✨", "Sparkles", listOf("ঝিকমিক", "জ্যোতি", "তারা", "sparkles")),
                EmojiItem("⚡", "High Voltage", listOf("বিদ্যুৎ", "বজ্রপাত", "lightning", "thunder")),
                EmojiItem("🔥", "Fire", listOf("আগুন", "অগ্নি", "হট", "fire", "flame", "lit")),
                EmojiItem("💥", "Collision", listOf("বিস্ফোরণ", "ধামাকা", "boom", "bang")),
                EmojiItem("☄️", "Comet", listOf("ধূমকেতু", "comet")),
                EmojiItem("🌈", "Rainbow", listOf("রংধনু", "রামধনু", "rainbow")),
                EmojiItem("🌪️", "Tornado", listOf("ঘূর্ণিঝড়", "তুফান", "tornado", "cyclone")),
                EmojiItem("🌫️", "Fog", listOf("কুয়াশা", "fog")),
                EmojiItem("🌬️", "Wind Face", listOf("বাতাস", "বায়ু", "wind")),
                EmojiItem("💧", "Droplet", listOf("জল", "পানি", "ফোঁটা", "water", "drop")),
                EmojiItem("💦", "Sweat Droplets", listOf("ঘামের ফোঁটা", "ছলাৎ", "splash")),
                EmojiItem("🫧", "Bubbles", listOf("বুদবুদ", "bubbles")),
                EmojiItem("🌊", "Water Wave", listOf("ঢেউ", "সাগর", "সমুদ্র", "wave", "ocean")),
                EmojiItem("❄️", "Snowflake", listOf("তুষারকণা", "বরফ", "snowflake", "snow")),
            )
        ),

        // ── 4. Food & Drink ──────────────────────────────────────────────────
        EmojiCategory(
            id = "food",
            title = "খাবার ও পানীয় (Food & Drink)",
            icon = "🍉",
            items = listOf(
                EmojiItem("🍏", "Green Apple", listOf("সবুজ আপেল", "apple", "fruit")),
                EmojiItem("🍎", "Red Apple", listOf("লাল আপেল", "apple")),
                EmojiItem("🍐", "Pear", listOf("নাশপাতি", "pear")),
                EmojiItem("🍊", "Tangerine", listOf("কমলা", "লেবু", "orange")),
                EmojiItem("🍋", "Lemon", listOf("লেবু", "টক", "lemon", "sour")),
                EmojiItem("🍌", "Banana", listOf("কলা", "ফল", "banana")),
                EmojiItem("🍉", "Watermelon", listOf("তরমুজ", "watermelon", "melon")),
                EmojiItem("🍇", "Grapes", listOf("আঙ্গুর", "grapes")),
                EmojiItem("🍓", "Strawberry", listOf("স্ট্রবেরি", "berry")),
                EmojiItem("🫐", "Blueberries", listOf("ব্লুবেরি", "blueberry")),
                EmojiItem("🍈", "Melon", listOf("ফুটি", "বাঙ্গি", "melon")),
                EmojiItem("🍒", "Cherries", listOf("চেরি", "cherry")),
                EmojiItem("🍑", "Peach", listOf("পিচ", "peach")),
                EmojiItem("🥭", "Mango", listOf("আম", "ফলের রাজা", "mango", "sweet")),
                EmojiItem("🍍", "Pineapple", listOf("আনারস", "pineapple")),
                EmojiItem("🥥", "Coconut", listOf("নারকেল", "ডাব", "coconut")),
                EmojiItem("🥝", "Kiwi Fruit", listOf("কিউই", "kiwi")),
                EmojiItem("🍅", "Tomato", listOf("টমেটো", "tomato")),
                EmojiItem("🥑", "Avocado", listOf("অ্যাভোকাডো", "avocado")),
                EmojiItem("🍆", "Eggplant", listOf("বেগুন", "বেগুনী", "eggplant", "brinjal")),
                EmojiItem("🥔", "Potato", listOf("আলু", "potato")),
                EmojiItem("🥕", "Carrot", listOf("গাজর", "carrot")),
                EmojiItem("🌽", "Ear of Corn", listOf("ভুট্টা", "corn", "maize")),
                EmojiItem("🌶️", "Hot Pepper", listOf("মরিচ", "ঝাল", "কাঁচামরিচ", "chili", "spicy")),
                EmojiItem("🫑", "Bell Pepper", listOf("ক্যাপসিকাম", "bell pepper")),
                EmojiItem("🥒", "Cucumber", listOf("শসা", "cucumber")),
                EmojiItem("🥬", "Leafy Green", listOf("শাক", "সবজি", "পালং শাক", "spinach", "salad")),
                EmojiItem("🥦", "Broccoli", listOf("ব্রকলি", "broccoli")),
                EmojiItem("🧄", "Garlic", listOf("রসুন", "garlic")),
                EmojiItem("🧅", "Onion", listOf("পেঁয়াজ", "onion")),
                EmojiItem("🥜", "Peanuts", listOf("বাদাম", "চীনাবাদাম", "peanut", "nut")),
                EmojiItem("🫘", "Beans", listOf("শিম", "মটরশুঁটি", "beans")),
                EmojiItem("🌰", "Chestnut", listOf("কাঠবাদাম", "chestnut")),
                EmojiItem("🍞", "Bread", listOf("রুটি", "পাউরুটি", "bread")),
                EmojiItem("🥐", "Croissant", listOf("ক্রোসান্ট", "croissant")),
                EmojiItem("🥖", "Baguette Bread", listOf("ফরাসি রুটি", "baguette")),
                EmojiItem("🫓", "Flatbread", listOf("নান", "পরোটা", "রুটি", "naan", "roti")),
                EmojiItem("🥨", "Pretzel", listOf("প্রেটজেল", "pretzel")),
                EmojiItem("🥯", "Bagel", listOf("ব্যাগেল", "bagel")),
                EmojiItem("🥞", "Pancakes", listOf("প্যানকেক", "pancake")),
                EmojiItem("🧇", "Waffle", listOf("ওয়াফেল", "waffle")),
                EmojiItem("🧀", "Cheese Wedge", listOf("পনির", "চিজ", "cheese")),
                EmojiItem("🍖", "Meat on Bone", listOf("মাংস", "গোশত", "meat", "bbq")),
                EmojiItem("🍗", "Poultry Leg", listOf("চিকেন", "মুরগির রান", "রোস্ট", "chicken", "drumstick")),
                EmojiItem("🥩", "Cut of Meat", listOf("গরুর মাংস", "স্টেক", "steak", "beef")),
                EmojiItem("🥓", "Bacon", listOf("বেকন", "মাংস", "bacon")),
                EmojiItem("🍔", "Hamburger", listOf("বার্গার", "ফাস্টফুড", "burger")),
                EmojiItem("🍟", "French Fries", listOf("ফ্রেঞ্চ ফ্রাই", "আলু ভাজা", "fries", "chips")),
                EmojiItem("🍕", "Pizza", listOf("পিজ্জা", "ইতালিয়ান", "pizza")),
                EmojiItem("🌭", "Hot Dog", listOf("হট ডগ", "hot dog")),
                EmojiItem("🥪", "Sandwich", listOf("স্যান্ডউইচ", "sandwich")),
                EmojiItem("🌮", "Taco", listOf("টাকো", "মেক্সিকান", "taco")),
                EmojiItem("🌯", "Burrito", listOf("বুরিতো", "burrito")),
                EmojiItem("🫔", "Tamale", listOf("তামালে", "tamale")),
                EmojiItem("🥙", "Stuffed Flatbread", listOf("শরমা", "রোল", "shawarma", "wrap")),
                EmojiItem("🧆", "Falafel", listOf("ফালাফেল", "বড়া", "falafel")),
                EmojiItem("🍳", "Cooking", listOf("ডিম ভাজা", "পোচ", "আমলেট", "egg", "fry")),
                EmojiItem("🥘", "Shallow Pan of Food", listOf("বিরিয়ানি", "খিচুড়ি", "ভুনা", "biryani", "pan")),
                EmojiItem("🍲", "Pot of Food", listOf("ঝোল", "তরকারি", "কালিয়া", "stew", "curry")),
                EmojiItem("🥣", "Bowl with Spoon", listOf("স্যুপ", "পায়েস", "ফিরনি", "soup", "cereal")),
                EmojiItem("🥗", "Green Salad", listOf("সালাদ", "শাকসবজি", "salad", "diet")),
                EmojiItem("🍿", "Popcorn", listOf("পপকর্ন", "মুভি", "popcorn")),
                EmojiItem("🧈", "Butter", listOf("মাখন", "ঘি", "butter", "ghee")),
                EmojiItem("🧂", "Salt", listOf("লবণ", "নুন", "salt")),
                EmojiItem("🥫", "Canned Food", listOf("ক্যান খাবার", "canned")),
                EmojiItem("🍱", "Bento Box", listOf("লাঞ্চ বক্স", "টিফিন", "bento")),
                EmojiItem("🍘", "Rice Cracker", listOf("চাল ভাজা", "মুড়ি", "cracker")),
                EmojiItem("🍙", "Rice Ball", listOf("ভাতের বল", "rice ball")),
                EmojiItem("🍚", "Cooked Rice", listOf("ভাত", "অন্ন", "চাল", "পোলাও", "rice", "boiled")),
                EmojiItem("🍛", "Curry Rice", listOf("কারি", "মাংসের ঝোল", "ভাত তরকারি", "curry", "rice")),
                EmojiItem("🍜", "Steaming Bowl", listOf("নুডলস", "রামেন", "ম্যাগি", "noodles", "ramen")),
                EmojiItem("🍝", "Spaghetti", listOf("স্প্যাগেটি", "পাস্তা", "pasta")),
                EmojiItem("🍠", "Roasted Sweet Potato", listOf("মিষ্টি আলু", "sweet potato")),
                EmojiItem("🍢", "Oden", listOf("কাবাব", "oden", "skewer")),
                EmojiItem("🍣", "Sushi", listOf("সুশি", "জাপানি", "sushi")),
                EmojiItem("🍤", "Fried Shrimp", listOf("চিংড়ি ফ্রাই", "পাকোড়া", "shrimp fry")),
                EmojiItem("🍥", "Fish Cake", listOf("ফিশ কেক", "fish cake")),
                EmojiItem("🥮", "Moon Cake", listOf("মুনকেক", "মিষ্টান্ন", "mooncake")),
                EmojiItem("🍡", "Dango", listOf("মিষ্টি বল", "dango")),
                EmojiItem("🥟", "Dumpling", listOf("মোমো", "দমপ্লিঙ", "momo", "dim sum")),
                EmojiItem("🥠", "Fortune Cookie", listOf("ভাগ্য বিস্কুট", "fortune cookie")),
                EmojiItem("🥡", "Takeout Box", listOf("খাবারের বাক্স", "takeout")),
                EmojiItem("🍦", "Soft Ice Cream", listOf("আইসক্রিম", "কর্ন", "ice cream")),
                EmojiItem("🍧", "Shaved Ice", listOf("বরফ চুস্কি", "shaved ice")),
                EmojiItem("🍨", "Ice Cream", listOf("আইসক্রিম বাটি", "dessert")),
                EmojiItem("🍩", "Doughnut", listOf("ডোনাট", "মিষ্টি", "donut")),
                EmojiItem("🍪", "Cookie", listOf("বিস্কুট", "কুকি", "biscuit", "cookie")),
                EmojiItem("🎂", "Birthday Cake", listOf("কেক", "জন্মদিন", "birthday", "cake")),
                EmojiItem("🍰", "Shortcake", listOf("পেস্ট্রি", "কেক", "pastry")),
                EmojiItem("🧁", "Cupcake", listOf("কাপকেক", "cupcake")),
                EmojiItem("🥧", "Pie", listOf("পাই", "pie")),
                EmojiItem("🍫", "Chocolate Bar", listOf("চকলেট", "মিষ্টি", "chocolate")),
                EmojiItem("🍬", "Candy", listOf("ক্যান্ডি", "টফি", "লজেন্স", "candy", "sweet")),
                EmojiItem("🍭", "Lollipop", listOf("ললিপপ", "lollipop")),
                EmojiItem("🍮", "Custard", listOf("পুডিং", "কাস্টার্ড", "pudding")),
                EmojiItem("🍯", "Honey Pot", listOf("মধু", "মধুর পাত্র", "honey")),
                EmojiItem("🍼", "Baby Bottle", listOf("দুধের বোতল", "ফিডার", "bottle")),
                EmojiItem("🥛", "Glass of Milk", listOf("দুধ", "এক গ্লাস দুধ", "milk")),
                EmojiItem("☕", "Hot Beverage", listOf("চা", "কফি", "গরম চা", "রং চা", "tea", "coffee")),
                EmojiItem("🫖", "Teapot", listOf("চা পাতা", "কেটলি", "দুধ চা", "teapot", "tea")),
                EmojiItem("🍵", "Teacup Without Handle", listOf("সবুজ চা", "গ্রিন টি", "green tea")),
                EmojiItem("🍶", "Sake", listOf("পানীয়", "sake")),
                EmojiItem("🍾", "Bottle with Popping Cork", listOf("শ্যাম্পেন", "celebrate")),
                EmojiItem("🍷", "Wine Glass", listOf("ওয়াইন", "wine")),
                EmojiItem("🍸", "Cocktail Glass", listOf("ককটেল", "cocktail")),
                EmojiItem("🍹", "Tropical Drink", listOf("শরবত", "জুস", "juice", "drink")),
                EmojiItem("🍺", "Beer Mug", listOf("বিয়ার", "beer")),
                EmojiItem("🍻", "Clinking Beer Mugs", listOf("চিয়ার্স", "cheers")),
                EmojiItem("🥂", "Clinking Glasses", listOf("চিয়ার্স", "শুভেচ্ছা", "toast")),
                EmojiItem("🥃", "Tumbler Glass", listOf("পানীয় গ্লাস", "whisky")),
                EmojiItem("🥤", "Cup with Straw", listOf("কোল্ড ড্রিংক", "সোডা", "সফট ড্রিংক", "cola", "soda")),
                EmojiItem("🧋", "Bubble Tea", listOf("বাবল টি", "বোবা চা", "boba", "bubble tea")),
                EmojiItem("🧃", "Beverage Box", listOf("জুস বক্স", "ফলের রস", "juice")),
                EmojiItem("🧉", "Mate", listOf("ভেষজ পানীয়", "mate")),
                EmojiItem("🧊", "Ice", listOf("বরফ", "ঠান্ডা", "ice", "cube")),
            )
        ),

        // ── 5. Activities & Sports ───────────────────────────────────────────
        EmojiCategory(
            id = "activities",
            title = "খেলাধুলা ও বিনোদন (Activities & Sports)",
            icon = "⚽",
            items = listOf(
                EmojiItem("⚽", "Soccer Ball", listOf("ফুটবল", "খেলা", "football", "soccer", "goal")),
                EmojiItem("🏏", "Cricket Game", listOf("ক্রিকেট", "ব্যাট বল", "মাশরাফি", "সাকিব", "cricket", "bat", "ball")),
                EmojiItem("🏀", "Basketball", listOf("বাস্কেটবল", "basketball")),
                EmojiItem("🏈", "American Football", listOf("আমেরিকান ফুটবল", "rugby")),
                EmojiItem("⚾", "Baseball", listOf("বেসবল", "baseball")),
                EmojiItem("🥎", "Softball", listOf("সফটবল", "softball")),
                EmojiItem("🎾", "Tennis", listOf("টেনিস", "tennis")),
                EmojiItem("🏐", "Volleyball", listOf("ভলিবল", "volleyball")),
                EmojiItem("🏉", "Rugby Football", listOf("রাগবি", "rugby")),
                EmojiItem("🥏", "Flying Disc", listOf("ফ্রিসবি", "frisbee")),
                EmojiItem("🎱", "Pool 8 Ball", listOf("বিলিয়ার্ড", "পুল", "pool", "billiards")),
                EmojiItem("🪀", "Yo-Yo", listOf("ইয়ো ইয়ো", "yoyo")),
                EmojiItem("🏓", "Ping Pong", listOf("টেবিল টেনিস", "পিংপং", "table tennis")),
                EmojiItem("🏸", "Badminton", listOf("ব্যাডমিন্টন", "শাটলকক", "কর্ক", "badminton")),
                EmojiItem("🏒", "Ice Hockey", listOf("আইস হকি", "hockey")),
                EmojiItem("🏑", "Field Hockey", listOf("ফিল্ড হকি", "হকি", "field hockey")),
                EmojiItem("🥍", "Lacrosse", listOf("ল্যাক্রোস", "lacrosse")),
                EmojiItem("🥅", "Goal Net", listOf("গোলপোস্ট", "জাল", "goal")),
                EmojiItem("⛳", "Flag in Hole", listOf("গলফ মাঠ", "golf")),
                EmojiItem("🪁", "Kite", listOf("ঘুড়ি", "উড়ানো", "kite", "shakrain")),
                EmojiItem("🏹", "Bow and Arrow", listOf("তির ধনুক", "তীরন্দাজ", "archery")),
                EmojiItem("🎣", "Fishing Pole", listOf("মাছ ধরা", "ছিপ", "fishing")),
                EmojiItem("🤿", "Diving Mask", listOf("ডাইভিং মাস্ক", "diving")),
                EmojiItem("🥊", "Boxing Glove", listOf("বক্সিং গ্লাভস", "ঘুসি", "boxing")),
                EmojiItem("🥋", "Martial Arts Uniform", listOf("কারাতে", "জুডো", "martial arts", "karate")),
                EmojiItem("🎽", "Running Shirt", listOf("জার্সি", "দৌড়", "jersey")),
                EmojiItem("🛹", "Skateboard", listOf("স্কেটবোর্ড", "skateboard")),
                EmojiItem("🛼", "Roller Skate", listOf("রোলার স্কেট", "roller skate")),
                EmojiItem("🛷", "Sled", listOf("স্লেজ গাড়ি", "sled")),
                EmojiItem("⛸️", "Ice Skate", listOf("আইস স্কেট", "ice skate")),
                EmojiItem("🥌", "Curling Stone", listOf("কার্লিং পাথর", "curling")),
                EmojiItem("🎯", "Bullseye", listOf("লক্ষ্যভেদ", "টার্গেট", "dart", "target")),
                EmojiItem("🎮", "Video Game", listOf("ভিডিও গেম", "গেমিং", "গেমপ্যাড", "game", "joystick")),
                EmojiItem("🕹️", "Joystick", listOf("জয়স্টিক", "আর্কেড", "joystick")),
                EmojiItem("🎰", "Slot Machine", listOf("স্লট মেশিন", "ক্যাসিনো", "casino")),
                EmojiItem("🎲", "Game Die", listOf("লুডু ছক্কা", "পাশা", "dice", "ludo")),
                EmojiItem("🧩", "Puzzle Piece", listOf("ধাঁধা", "পাজল", "puzzle")),
                EmojiItem("♟️", "Chess Pawn", listOf("দাবা", "ঘুঁটি", "বোড়ে", "chess")),
                EmojiItem("🎭", "Performing Arts", listOf("নাটক", "মঞ্চ", "theater", "acting")),
                EmojiItem("🎨", "Artist Palette", listOf("রং তুলি", "চিত্রকর্ম", "art", "painting")),
                EmojiItem("🧵", "Thread", listOf("সুতা", "সেলাই", "thread")),
                EmojiItem("🪡", "Sewing Needle", listOf("সুঁচ", "সেলাই", "needle")),
                EmojiItem("🧶", "Yarn", listOf("উলের বল", "yarn")),
                EmojiItem("🎤", "Microphone", listOf("মাইক", "গান গাওয়া", "mic", "sing")),
                EmojiItem("🎧", "Headphone", listOf("হেডফোন", "গান শোনা", "headphones")),
                EmojiItem("🎼", "Musical Score", listOf("সুর", "সংগীত স্বরলিপি", "music score")),
                EmojiItem("🎹", "Musical Keyboard", listOf("পিয়ানো", "কিবোর্ড", "piano")),
                EmojiItem("🥁", "Drum", listOf("ঢোল", "ড্রাম", "drum")),
                EmojiItem("🎷", "Saxophone", listOf("স্যাক্সোফোন", "saxophone")),
                EmojiItem("🎺", "Trumpet", listOf("ট্রাম্পেট", "তূরী", "trumpet")),
                EmojiItem("🎸", "Guitar", listOf("গিটার", "সঙ্গীত", "guitar")),
                EmojiItem("🪕", "Banjo", listOf("ব্যাঞ্জো", "দোতারা", "banjo")),
                EmojiItem("🎻", "Violin", listOf("বেহালা", "violin")),
                EmojiItem("🎬", "Clapper Board", listOf("সিনেমা শুটিং", "কাট", "clapper", "movie")),
                EmojiItem("🏆", "Trophy", listOf("ট্রফি", "বিজয়", "পুরস্কার", "trophy", "winner")),
                EmojiItem("🥇", "1st Place Medal", listOf("প্রথম স্থান", "স্বর্ণপদক", "gold medal", "first")),
                EmojiItem("🥈", "2nd Place Medal", listOf("দ্বিতীয় স্থান", "রৌপ্যপদক", "silver medal")),
                EmojiItem("🥉", "3rd Place Medal", listOf("তৃতীয় স্থান", "ব্রোঞ্জ পদক", "bronze medal")),
                EmojiItem("🏅", "Sports Medal", listOf("পদক", "মেডেল", "medal")),
                EmojiItem("🎖️", "Military Medal", listOf("সামরিক পদক", "honor")),
                EmojiItem("🎫", "Ticket", listOf("টিকেট", "টিকিট", "ticket")),
                EmojiItem("🎟️", "Admission Tickets", listOf("প্রবেশ টিকিট", "movie ticket")),
                EmojiItem("🎪", "Circus Tent", listOf("সার্কাস তাবু", "circus")),
            )
        ),

        // ── 6. Travel & Places ───────────────────────────────────────────────
        EmojiCategory(
            id = "travel",
            title = "ভ্রমণ ও স্থান (Travel & Places)",
            icon = "🚗",
            items = listOf(
                EmojiItem("🚗", "Automobile", listOf("গাড়ি", "কার", "মোটরগাড়ি", "car", "drive")),
                EmojiItem("🚕", "Taxi", listOf("ট্যাক্সি", "ক্যাব", "taxi", "cab")),
                EmojiItem("🚙", "Sport Utility Vehicle", listOf("জিপ", "এসইউভি", "suv", "jeep")),
                EmojiItem("🚌", "Bus", listOf("বাস", "যাত্রীবাহী বাস", "bus")),
                EmojiItem("🚎", "Trolleybus", listOf("ট্রলিবাস", "trolley")),
                EmojiItem("🏎️", "Racing Car", listOf("রেসিং কার", "রেস", "racing car")),
                EmojiItem("🚓", "Police Car", listOf("পুলিশের গাড়ি", "police car")),
                EmojiItem("🚑", "Ambulance", listOf("অ্যাম্বুলেন্স", "রোগীবাহী গাড়ি", "ambulance", "hospital")),
                EmojiItem("🚒", "Fire Engine", listOf("দমকল গাড়ি", "আগুন নেভানো", "fire truck")),
                EmojiItem("🚐", "Minibus", listOf("মাইক্রোবাস", "ভ্যান", "minibus", "micro")),
                EmojiItem("🛻", "Pickup Truck", listOf("পিকআপ", "pickup")),
                EmojiItem("🚚", "Delivery Truck", listOf("ট্রাক", "মালবাহী", "truck")),
                EmojiItem("🚛", "Articulated Lorry", listOf("বড় লরি", "lorry")),
                EmojiItem("🚜", "Tractor", listOf("ট্রাক্টর", "চাষ", "tractor")),
                EmojiItem("🛵", "Motor Scooter", listOf("স্কুটি", "scooter")),
                EmojiItem("🏍️", "Motorcycle", listOf("মোটরসাইকেল", "বাইক", "bike", "motorcycle")),
                EmojiItem("🛺", "Auto Rickshaw", listOf("সিএনজি", "অটোরিকশা", "টুকটুক", "rickshaw", "cng", "tuktuk")),
                EmojiItem("🚲", "Bicycle", listOf("সাইকেল", "বাইসাইকেল", "bicycle", "cycle")),
                EmojiItem("🛴", "Kick Scooter", listOf("কিক স্কুটার", "kick scooter")),
                EmojiItem("🚨", "Police Car Light", listOf("সাইরেন", "জরুরি বাতি", "siren", "emergency")),
                EmojiItem("⛽", "Fuel Pump", listOf("পেট্রোল পাম্প", "তেল", "fuel", "gas")),
                EmojiItem("🛑", "Stop Sign", listOf("থামুন চিহ্ন", "stop")),
                EmojiItem("🚦", "Vertical Traffic Light", listOf("ট্রাফিক সিগনাল", "বাতি", "traffic light")),
                EmojiItem("🚥", "Horizontal Traffic Light", listOf("সিগনাল বাতি", "signal")),
                EmojiItem("🚧", "Construction", listOf("রাস্তার কাজ", "ব্যারিকেড", "construction")),
                EmojiItem("⚓", "Anchor", listOf("নোঙ্গর", "জাহাজ", "anchor")),
                EmojiItem("⛵", "Sailboat", listOf("পালতোলা নৌকা", "নৌকা", "boat", "sail")),
                EmojiItem("🛶", "Canoe", listOf("ডিঙি নৌকা", "canoe")),
                EmojiItem("🚤", "Speedboat", listOf("স্পিডবোট", "speedboat")),
                EmojiItem("🛳️", "Passenger Ship", listOf("যাত্রীবাহী জাহাজ", "ক্রুজ", "cruise ship")),
                EmojiItem("⛴️", "Ferry", listOf("ফেরি", "লঞ্চ", "ferry", "launch")),
                EmojiItem("🚢", "Ship", listOf("জাহাজ", "পণ্যবাহী", "ship")),
                EmojiItem("✈️", "Airplane", listOf("বিমান", "উড়োজাহাজ", "ফ্লাইট", "airplane", "flight")),
                EmojiItem("🛫", "Airplane Departure", listOf("বিমান উড্ডয়ন", "রওনা", "departure")),
                EmojiItem("🛬", "Airplane Arrival", listOf("বিমান অবতরণ", "পৌঁছানো", "arrival")),
                EmojiItem("🪂", "Parachute", listOf("প্যারাস্যুট", "parachute")),
                EmojiItem("💺", "Seat", listOf("সিট", "আসন", "seat")),
                EmojiItem("🚁", "Helicopter", listOf("হেলিকপ্টার", "helicopter")),
                EmojiItem("🚀", "Rocket", listOf("রকেট", "মহাকাশ", "rocket", "space")),
                EmojiItem("🛸", "Flying Saucer", listOf("ইউএফও", "ufo")),
                EmojiItem("🚂", "Locomotive", listOf("রেল ইঞ্জিন", "বাষ্পীয়", "train", "steam")),
                EmojiItem("🚆", "Train", listOf("ট্রেন", "রেলগাড়ি", "rail")),
                EmojiItem("🚇", "Metro", listOf("মেট্রোরেল", "পাতালরেল", "metro", "subway")),
                EmojiItem("🚊", "Tram", listOf("ট্রাম", "tram")),
                EmojiItem("🚉", "Station", listOf("রেল স্টেশন", "station")),
                EmojiItem("🏖️", "Beach with Umbrella", listOf("সমুদ্র সৈকত", "কক্সবাজার", "beach")),
                EmojiItem("🏝️", "Desert Island", listOf("সেন্টমার্টিন", "দ্বীপ", "island")),
                EmojiItem("🏜️", "Desert", listOf("মরুভূমি", "বালু", "desert")),
                EmojiItem("🏕️", "Camping", listOf("ক্যাম্পিং", "তাবু", "tent")),
                EmojiItem("🏠", "House", listOf("বাড়ি", "ঘর", "বাসা", "house", "home")),
                EmojiItem("🏡", "House with Garden", listOf("বাগানসহ বাড়ি", "garden")),
                EmojiItem("🏢", "Office Building", listOf("অফিস ভবন", "দালান", "office")),
                EmojiItem("🏣", "Japanese Post Office", listOf("ডাকঘর", "post office")),
                EmojiItem("🏥", "Hospital", listOf("হাসপাতাল", "ক্লিনিক", "hospital", "clinic")),
                EmojiItem("🏦", "Bank", listOf("ব্যাংক", "টাকা জমা", "bank")),
                EmojiItem("🏨", "Hotel", listOf("হোটেল", "থাকা", "hotel")),
                EmojiItem("🏪", "Convenience Store", listOf("দোকান", "মুদির দোকান", "store")),
                EmojiItem("🏫", "School", listOf("বিদ্যালয়", "স্কুল", "কলেজ", "school")),
                EmojiItem("🏬", "Department Store", listOf("শপিং মল", "mall")),
                EmojiItem("🏭", "Factory", listOf("কারখানা", "গার্মেন্টস", "factory")),
                EmojiItem("🏰", "Castle", listOf("দুর্গ", "রাজপ্রাসাদ", "castle")),
                EmojiItem("🕌", "Mosque", listOf("মসজিদ", "নামাজ", "বায়তুল মোকাররম", "mosque", "islam")),
                EmojiItem("🕋", "Kaaba", listOf("কাবা শরিফ", "মক্কা", "হজ", "kaaba", "hajj")),
                EmojiItem("🛕", "Hindu Temple", listOf("মন্দির", "পূজা", "temple", "puja")),
                EmojiItem("⛪", "Church", listOf("গির্জা", "চার্চ", "church")),
                EmojiItem("🏙️", "Cityscape", listOf("শহর", "ঢাকা", "city")),
                EmojiItem("🌅", "Sunrise", listOf("সূর্যোদয়", "ভোর", "morning")),
                EmojiItem("🌄", "Sunrise Over Mountains", listOf("পাহাড়ে সূর্যোদয়", "sunrise")),
                EmojiItem("🌇", "Sunset", listOf("সূর্যাস্ত", "সন্ধ্যা", "sunset")),
                EmojiItem("🌉", "Bridge at Night", listOf("পদ্মা সেতু", "সেতু", "bridge")),
                EmojiItem("🌋", "Volcano", listOf("আগ্নেয়গিরি", "volcano")),
                EmojiItem("⛰️", "Mountain", listOf("পাহাড়", "পর্বত", "mountain")),
                EmojiItem("🏔️", "Snow-Capped Mountain", listOf("হিমালয়", "বরফ পাহাড়", "himalayas")),
                EmojiItem("🗺️", "World Map", listOf("বিশ্ব মানচিত্র", "মানচিত্র", "map")),
                EmojiItem("🧭", "Compass", listOf("কম্পাস", "দিক নির্ণয়", "compass")),
            )
        ),

        // ── 7. Objects ───────────────────────────────────────────────────────
        EmojiCategory(
            id = "objects",
            title = "দৈনন্দিন বস্তু (Objects)",
            icon = "💡",
            items = listOf(
                EmojiItem("💡", "Light Bulb", listOf("বাল্ব", "বুদ্ধি", "আইডিয়া", "idea", "light")),
                EmojiItem("📱", "Mobile Phone", listOf("ফোন", "মোবাইল", "স্মার্টফোন", "phone", "cell")),
                EmojiItem("💻", "Laptop", listOf("ল্যাপটপ", "কম্পিউটার", "computer", "pc")),
                EmojiItem("🖥️", "Desktop Computer", listOf("ডেস্কটপ", "পিসি", "monitor")),
                EmojiItem("⌨️", "Keyboard", listOf("কিবোর্ড", "লেখনী", "keyboard", "type")),
                EmojiItem("🖱️", "Computer Mouse", listOf("মাউস", "mouse")),
                EmojiItem("🖨️", "Printer", listOf("প্রিন্টার", "ছাপা", "printer")),
                EmojiItem("📷", "Camera", listOf("ক্যামেরা", "ছবি", "photo")),
                EmojiItem("📸", "Camera with Flash", listOf("ফ্ল্যাশ ক্যামেরা", "camera flash")),
                EmojiItem("📹", "Video Camera", listOf("ভিডিও ক্যামেরা", "video")),
                EmojiItem("🎥", "Movie Camera", listOf("সিনেমা", "চলচ্চিত্র", "movie", "film")),
                EmojiItem("📺", "Television", listOf("টিভি", "টেলিভিশন", "tv")),
                EmojiItem("📻", "Radio", listOf("রেডিও", "বেতার", "radio")),
                EmojiItem("⏰", "Alarm Clock", listOf("অ্যালার্ম ঘড়ি", "সময়", "clock", "wake up")),
                EmojiItem("⌚", "Watch", listOf("হাতঘড়ি", "ঘড়ি", "watch")),
                EmojiItem("⌛", "Hourglass Done", listOf("বালুঘড়ি", "সময় শেষ", "time", "sand")),
                EmojiItem("⏳", "Hourglass Not Done", listOf("চলমান সময়", "loading")),
                EmojiItem("🔋", "Battery", listOf("ব্যাটারি", "চার্জ", "charge", "power")),
                EmojiItem("🪫", "Low Battery", listOf("লো ব্যাটারি", "চার্জ শেষ", "low battery")),
                EmojiItem("🔌", "Electric Plug", listOf("প্লাগ", "বিদ্যুৎ", "electric")),
                EmojiItem("🔦", "Flashlight", listOf("টর্চলাইট", "আলো", "torch")),
                EmojiItem("🕯️", "Candle", listOf("মোমবাতি", "candle")),
                EmojiItem("🪔", "Diya Lamp", listOf("প্রদীপ", "মাটির প্রদীপ", "diya", "lamp")),
                EmojiItem("💰", "Money Bag", listOf("টাকা", "অর্থ", "ধন", "টাকার থলি", "money", "rich", "cash")),
                EmojiItem("💵", "Dollar Banknote", listOf("নোট", "ডলার", "টাকা", "currency")),
                EmojiItem("🪙", "Coin", listOf("পয়সা", "কয়েন", "coin")),
                EmojiItem("💳", "Credit Card", listOf("কার্ড", "ক্রেডিট কার্ড", "visa", "mastercard")),
                EmojiItem("💎", "Gem Stone", listOf("হীরা", "রত্ন", "diamond", "jewel")),
                EmojiItem("⚖️", "Balance Scale", listOf("দাঁড়িপাল্লা", "আইন", "বিচার", "justice", "law")),
                EmojiItem("🔧", "Wrench", listOf("রেঞ্চ", "মেরামত", "tool", "fix")),
                EmojiItem("🔨", "Hammer", listOf("হাতুড়ি", "নির্মাণ", "hammer")),
                EmojiItem("🪓", "Axe", listOf("কুঠার", "axe")),
                EmojiItem("🧰", "Toolbox", listOf("টুলবক্স", "যন্ত্রপাতি", "toolbox")),
                EmojiItem("💣", "Bomb", listOf("বোমা", "বিস্ফোরণ", "bomb", "blast")),
                EmojiItem("🔪", "Kitchen Knife", listOf("ছুরি", "চাকু", "knife")),
                EmojiItem("🗡️", "Dagger", listOf("তলোয়ার", "ছুরি", "sword")),
                EmojiItem("🛡️", "Shield", listOf("ঢাল", "সুরক্ষা", "shield", "protect")),
                EmojiItem("🔑", "Key", listOf("চাবি", "গোপন", "key", "password")),
                EmojiItem("🗝️", "Old Key", listOf("পুরোনো চাবি", "old key")),
                EmojiItem("🔒", "Locked", listOf("তালা বন্ধ", "সুরক্ষিত", "lock", "secure")),
                EmojiItem("🔓", "Unlocked", listOf("তালা খোলা", "মুক্ত", "unlock")),
                EmojiItem("✉️", "Envelope", listOf("চিঠি", "খাম", "মেইল", "email", "letter")),
                EmojiItem("📩", "Envelope with Arrow", listOf("ইনবক্স", "নতুন মেইল", "inbox")),
                EmojiItem("📦", "Package", listOf("পার্সেল", "বক্স", "parcel", "box")),
                EmojiItem("📫", "Closed Mailbox with Raised Flag", listOf("লেটারবক্স", "mailbox")),
                EmojiItem("📝", "Memo", listOf("নোট", "কাগজ", "memo", "note")),
                EmojiItem("📄", "Page Facing Up", listOf("দলিল", "কাগজপত্র", "document")),
                EmojiItem("📁", "File Folder", listOf("ফোল্ডার", "নথি", "folder")),
                EmojiItem("📅", "Calendar", listOf("ক্যালেন্ডার", "তারিখ", "calendar", "date")),
                EmojiItem("📌", "Pushpin", listOf("পিন", "আটকে রাখা", "pin")),
                EmojiItem("📍", "Round Pushpin", listOf("লোকেশন পিন", "ম্যাপ পিন", "location")),
                EmojiItem("📎", "Paperclip", listOf("পেপারক্লিপ", "সংযুক্তি", "clip", "attach")),
                EmojiItem("✂️", "Scissors", listOf("কাঁচি", "কাটা", "scissors", "cut")),
                EmojiItem("📐", "Triangular Ruler", listOf("ত্রিকোণী স্কেল", "scale")),
                EmojiItem("📏", "Straight Ruler", listOf("রুলার", "স্কেল", "ruler")),
                EmojiItem("🔍", "Magnifying Glass Left", listOf("অনুসন্ধান", "খোঁজা", "search", "zoom")),
                EmojiItem("🔎", "Magnifying Glass Right", listOf("খোঁজা", "জুম", "find")),
                EmojiItem("🔔", "Bell", listOf("ঘণ্টা", "নোটিফিকেশন", "bell", "alert")),
                EmojiItem("🔕", "Bell with Slash", listOf("মিউট", "নীরব", "mute")),
                EmojiItem("📚", "Books", listOf("বই", "কিতাব", "পড়াশোনা", "books", "study")),
                EmojiItem("📖", "Open Book", listOf("খোলা বই", "পড়া", "book", "read")),
                EmojiItem("📕", "Closed Book", listOf("লাল বই", "red book")),
                EmojiItem("🎓", "Graduation Cap", listOf("সমাবর্তন", "ডিগ্রি", "পাস", "graduate")),
                EmojiItem("🎒", "Backpack", listOf("স্কুল ব্যাগ", "ব্যাগ", "bag")),
                EmojiItem("🎁", "Wrapped Gift", listOf("উপহার", "গিফট", "gift", "present")),
                EmojiItem("🎈", "Balloon", listOf("বেলুন", "উৎসব", "balloon")),
                EmojiItem("🎉", "Party Popper", listOf("উদযাপন", "শুভেচ্ছা", "অভিনন্দন", "celebration", "party", "congrats")),
                EmojiItem("🎊", "Confetti Ball", listOf("কনফেটি", "আনন্দ", "confetti")),
                EmojiItem("🎏", "Carp Streamer", listOf("মাছের পতাকা", "streamer")),
                EmojiItem("🎀", "Ribbon", listOf("ফিতা", "রিবন", "ribbon")),
                EmojiItem("🔮", "Crystal Ball", listOf("জাদু বল", "ভবিষ্যত", "crystal ball")),
                EmojiItem("🧿", "Nazar Amulet", listOf("নজর তাবিজ", "বদনজর", "evil eye", "nazar")),
                EmojiItem("🪬", "Hamsa", listOf("হামসা", "প্রতিরক্ষা হাত", "hamsa")),
                EmojiItem("📿", "Prayer Beads", listOf("তসবিহ", "জপমালা", "tasbih", "beads")),
                EmojiItem("🧸", "Teddy Bear", listOf("টেডি বিয়ার", "পুতুল", "teddy")),
                EmojiItem("🩺", "Stethoscope", listOf("স্টেথোস্কোপ", "চিকিৎসক", "doctor")),
                EmojiItem("🩹", "Adhesive Bandage", listOf("ব্যান্ডেজ", "হ্যান্ডিপ্লাস্ট", "bandage")),
                EmojiItem("💊", "Pill", listOf("ওষুধ", "ট্যাবলেট", "ক্যাপসুল", "medicine")),
                EmojiItem("💉", "Syringe", listOf("ইনজেকশন", "টিকা", "vaccine", "injection")),
                EmojiItem("🧬", "DNA", listOf("ডিএনএ", "জিন", "dna")),
                EmojiItem("🔬", "Microscope", listOf("অণুবীক্ষণ যন্ত্র", "microscope")),
                EmojiItem("🔭", "Telescope", listOf("দূরবীক্ষণ যন্ত্র", "telescope")),
                EmojiItem("📡", "Satellite Antenna", listOf("ডিশ এন্টেনা", "স্যাটেলাইট", "antenna")),
                EmojiItem("🧯", "Fire Extinguisher", listOf("অগ্নি নির্বাপক", "fire extinguisher")),
                EmojiItem("🧲", "Magnet", listOf("চৌম্বক", "আকর্ষণ", "magnet")),
                EmojiItem("🪜", "Ladder", listOf("মই", "ladder")),
                EmojiItem("🪣", "Bucket", listOf("বালতি", "bucket")),
                EmojiItem("🧴", "Lotion Bottle", listOf("লোশন", "তেল", "lotion")),
                EmojiItem("🧼", "Soap", listOf("সাবান", "পরিষ্কার", "soap")),
                EmojiItem("🪥", "Toothbrush", listOf("টুথব্রাশ", "দাঁত মাজা", "toothbrush")),
                EmojiItem("🧽", "Sponge", listOf("স্পঞ্জ", "sponge")),
                EmojiItem("🪞", "Mirror", listOf("আয়না", "দর্পণ", "mirror")),
                EmojiItem("🪟", "Window", listOf("জানালা", "window")),
                EmojiItem("🚪", "Door", listOf("দরজা", "door")),
                EmojiItem("🛏️", "Bed", listOf("বিছানা", "খাট", "bed")),
                EmojiItem("🛋️", "Couch and Lamp", listOf("সোফা", "ড্রয়িংরুম", "sofa")),
                EmojiItem("🪑", "Chair", listOf("চেয়ার", "কেদারা", "chair")),
                EmojiItem("👕", "T-Shirt", listOf("টি-শার্ট", "জামা", "shirt")),
                EmojiItem("👖", "Jeans", listOf("জিন্স", "প্যান্ট", "pants")),
                EmojiItem("👗", "Dress", listOf("পোশাক", "ফ্রক", "dress")),
                EmojiItem("👘", "Kimono", listOf("কিমোনো", "kimono")),
                EmojiItem("🥻", "Sari", listOf("শাড়ি", "বাঙালি পোশাক", "sari", "bengali")),
                EmojiItem("🩱", "One-Piece Swimsuit", listOf("সাঁতারের পোশাক", "swimsuit")),
                EmojiItem("👠", "High-Heeled Shoe", listOf("হিল জুতো", "heel")),
                EmojiItem("👟", "Running Shoe", listOf("কেডস", "জুতো", "sneakers")),
                EmojiItem("👑", "Crown", listOf("মুকুট", "রাজা", "crown")),
                EmojiItem("🧢", "Billed Cap", listOf("ক্যাপ", "টুপি", "cap")),
                EmojiItem("💍", "Ring", listOf("আংটি", "হীরার আংটি", "বিয়ে", "ring")),
                EmojiItem("🕶️", "Sunglasses", listOf("রোদচশমা", "sunglasses")),
            )
        ),

        // ── 8. Symbols ───────────────────────────────────────────────────────
        EmojiCategory(
            id = "symbols",
            title = "প্রতীক ও চিহ্ন (Symbols)",
            icon = "❤️",
            items = listOf(
                EmojiItem("❤️", "Red Heart", listOf("ভালোবাসা", "হৃদয়", "প্রেম", "love", "heart")),
                EmojiItem("🩷", "Pink Heart", listOf("গোলাপি হৃদয়", "pink heart")),
                EmojiItem("🧡", "Orange Heart", listOf("কমলা হৃদয়", "orange heart")),
                EmojiItem("💛", "Yellow Heart", listOf("হলুদ হৃদয়", "বন্ধুত্ব", "friendship")),
                EmojiItem("💚", "Green Heart", listOf("সবুজ হৃদয়", "প্রকৃতি", "green heart")),
                EmojiItem("💙", "Blue Heart", listOf("নীল হৃদয়", "শান্তি", "blue heart")),
                EmojiItem("🩵", "Light Blue Heart", listOf("হালকা নীল হৃদয়", "light blue")),
                EmojiItem("💜", "Purple Heart", listOf("বেগুনি হৃদয়", "purple heart")),
                EmojiItem("🖤", "Black Heart", listOf("কালো হৃদয়", "black heart")),
                EmojiItem("🩶", "Grey Heart", listOf("ধূসর হৃদয়", "grey heart")),
                EmojiItem("🤍", "White Heart", listOf("সাদা হৃদয়", "পবিত্র", "pure", "white heart")),
                EmojiItem("🤎", "Brown Heart", listOf("বাদামী হৃদয়", "brown heart")),
                EmojiItem("💔", "Broken Heart", listOf("ভাঙা হৃদয়", "কষ্ট", "বিরহ", "broken heart")),
                EmojiItem("❤️‍🔥", "Heart on Fire", listOf("জ্বলন্ত হৃদয়", "উত্তাল প্রেম", "heart fire")),
                EmojiItem("❤️‍🩹", "Mending Heart", listOf("জোড়া লাগা হৃদয়", "mending heart")),
                EmojiItem("❣️", "Heart Exclamation", listOf("হৃদয় আশ্চর্য", "heart mark")),
                EmojiItem("💕", "Two Hearts", listOf("দুই হৃদয়", "love")),
                EmojiItem("💞", "Revolving Hearts", listOf("ঘূর্ণায়মান হৃদয়", "revolving hearts")),
                EmojiItem("💓", "Beating Heart", listOf("হৃদস্পন্দন", "ধুকপুক", "heartbeat")),
                EmojiItem("💗", "Growing Heart", listOf("ক্রমবর্ধমান হৃদয়", "growing heart")),
                EmojiItem("💖", "Sparkling Heart", listOf("উজ্জ্বল ভালোবাসা", "sparkling heart")),
                EmojiItem("💘", "Heart with Arrow", listOf("তিরবিদ্ধ হৃদয়", "কিউপিড", "cupid")),
                EmojiItem("💝", "Heart with Ribbon", listOf("উপহার হৃদয়", "gift heart")),
                EmojiItem("💟", "Heart Decoration", listOf("হৃদয় সজ্জা", "heart deco")),
                EmojiItem("☮️", "Peace Symbol", listOf("শান্তি প্রতীক", "peace")),
                EmojiItem("✝️", "Latin Cross", listOf("ক্রুশ", "খ্রিস্টান", "cross")),
                EmojiItem("☪️", "Star and Crescent", listOf("চাঁদ তারা", "ইসলাম", "islam", "crescent")),
                EmojiItem("🕉️", "Om", listOf("ওঁ", "হিন্দু", "সনাতন", "om")),
                EmojiItem("☸️", "Wheel of Dharma", listOf("ধর্মচক্র", "বৌদ্ধ", "dharma")),
                EmojiItem("✡️", "Star of David", listOf("দাউদের তারকা", "jewish")),
                EmojiItem("☯️", "Yin Yang", listOf("ইন ইয়াং", "ভারসাম্য", "yin yang")),
                EmojiItem("🛐", "Place of Worship", listOf("উপাসনালয়", "প্রার্থনা", "worship")),
                EmojiItem("♈", "Aries", listOf("মেষ রাশি", "aries")),
                EmojiItem("♉", "Taurus", listOf("বৃষ রাশি", "taurus")),
                EmojiItem("♊", "Gemini", listOf("মিথুন রাশি", "gemini")),
                EmojiItem("♋", "Cancer", listOf("কর্কট রাশি", "cancer")),
                EmojiItem("♌", "Leo", listOf("সিংহ রাশি", "leo")),
                EmojiItem("♍", "Virgo", listOf("কন্যা রাশি", "virgo")),
                EmojiItem("♎", "Libra", listOf("তুলা রাশি", "libra")),
                EmojiItem("♏", "Scorpio", listOf("বৃশ্চিক রাশি", "scorpio")),
                EmojiItem("♐", "Sagittarius", listOf("ধনু রাশি", "sagittarius")),
                EmojiItem("♑", "Capricorn", listOf("মকর রাশি", "capricorn")),
                EmojiItem("♒", "Aquarius", listOf("কুম্ভ রাশি", "aquarius")),
                EmojiItem("♓", "Pisces", listOf("মীন রাশি", "pisces")),
                EmojiItem("⛎", "Ophiuchus", listOf("সর্প রাশি", "ophiuchus")),
                EmojiItem("💯", "Hundred Points", listOf("একশ", "শতভাগ", "পারফেক্ট", "100", "perfect")),
                EmojiItem("💢", "Anger Symbol", listOf("রাগের চিহ্ন", "anger")),
                EmojiItem("💬", "Speech Balloon", listOf("কথোপকথন", "মেসেজ", "chat", "speech")),
                EmojiItem("👁️‍🗨️", "Eye in Speech Bubble", listOf("চোখের বাবল", "witness")),
                EmojiItem("🗯️", "Right Anger Bubble", listOf("রাগের বাবল", "shout")),
                EmojiItem("💭", "Thought Balloon", listOf("চিন্তা বাবল", "thought")),
                EmojiItem("💤", "Zzz", listOf("ঘুম", "ঘোর", "sleep", "zzz")),
                EmojiItem("🎵", "Musical Note", listOf("গান", "সুর", "music", "song")),
                EmojiItem("🎶", "Musical Notes", listOf("সংগীত", "সুরলহরী", "notes")),
                EmojiItem("🔇", "Muted Speaker", listOf("শব্দহীন", "নীরব", "mute")),
                EmojiItem("🔈", "Speaker Low Volume", listOf("কম শব্দ", "volume low")),
                EmojiItem("🔉", "Speaker Medium Volume", listOf("মাঝারি শব্দ", "volume medium")),
                EmojiItem("🔊", "Speaker High Volume", listOf("উচ্চ শব্দ", "সাউন্ড", "volume high")),
                EmojiItem("📢", "Loudspeaker", listOf("লাউডস্পিকার", "ঘোষণা", "announcement")),
                EmojiItem("📣", "Megaphone", listOf("মেগাফোন", "প্রচার", "megaphone")),
                EmojiItem("🔔", "Bell", listOf("ঘণ্টা", "নোটিফিকেশন", "bell")),
                EmojiItem("🔕", "Bell with Slash", listOf("ঘণ্টা বন্ধ", "no bell")),
                EmojiItem("🏧", "ATM Sign", listOf("এটিএম", "টাকা তোলা", "atm")),
                EmojiItem("♿", "Wheelchair Symbol", listOf("প্রতিবন্ধী", "হুইলচেয়ার", "wheelchair")),
                EmojiItem("🚹", "Men's Room", listOf("পুরুষ শৌচাগার", "mens room")),
                EmojiItem("🚺", "Women's Room", listOf("মহিলা শৌচাগার", "womens room")),
                EmojiItem("🚻", "Restroom", listOf("টয়লেট", "শৌচাগার", "washroom", "toilet")),
                EmojiItem("🚼", "Baby Symbol", listOf("শিশু চিহ্ন", "baby")),
                EmojiItem("⚠️", "Warning", listOf("সতর্কতা", "বিপদ", "warning", "caution")),
                EmojiItem("⛔", "No Entry", listOf("প্রবেশ নিষেধ", "no entry")),
                EmojiItem("🚫", "Prohibited", listOf("নিষিদ্ধ", "না", "prohibited")),
                EmojiItem("🚷", "No Pedestrians", listOf("হাঁটা নিষেধ", "no pedestrians")),
                EmojiItem("🔞", "No One Under Eighteen", listOf("১৮+", "প্রাপ্তবয়স্ক", "18+")),
                EmojiItem("☢️", "Radioactive", listOf("তেজস্ক্রিয়", "radioactive")),
                EmojiItem("☣️", "Biohazard", listOf("জীবাণু ঝুঁকি", "biohazard")),
                EmojiItem("⬆️", "Up Arrow", listOf("উপর তীর", "up arrow")),
                EmojiItem("↗️", "Up-Right Arrow", listOf("উত্তর-পূর্ব তীর", "up right")),
                EmojiItem("➡️", "Right Arrow", listOf("ডান তীর", "right arrow")),
                EmojiItem("↘️", "Down-Right Arrow", listOf("দক্ষিণ-পূর্ব তীর", "down right")),
                EmojiItem("⬇️", "Down Arrow", listOf("নিচ তীর", "down arrow")),
                EmojiItem("↙️", "Down-Left Arrow", listOf("দক্ষিণ-পশ্চিম তীর", "down left")),
                EmojiItem("⬅️", "Left Arrow", listOf("বাম তীর", "left arrow")),
                EmojiItem("↖️", "Up-Left Arrow", listOf("উত্তর-পশ্চিম তীর", "up left")),
                EmojiItem("↕️", "Up-Down Arrow", listOf("উপর নিচ তীর", "up down")),
                EmojiItem("↔️", "Left-Right Arrow", listOf("বাম ডান তীর", "left right")),
                EmojiItem("↩️", "Right Arrow Curving Left", listOf("পূর্বাবস্থা", "আনডু", "undo", "return")),
                EmojiItem("↪️", "Left Arrow Curving Right", listOf("পুনরাবৃত্তি", "রিডু", "redo")),
                EmojiItem("⤴️", "Right Arrow Curving Up", listOf("বাঁকানো তীর", "curve up")),
                EmojiItem("⤵️", "Right Arrow Curving Down", listOf("বাঁকানো নিচ তীর", "curve down")),
                EmojiItem("🔄", "Counterclockwise Arrows Button", listOf("রিফ্রেশ", "রিলোড", "refresh", "sync")),
                EmojiItem("🔃", "Clockwise Vertical Arrows", listOf("পুনরায় লোড", "reload")),
                EmojiItem("🔙", "Back Arrow", listOf("পেছনে", "back")),
                EmojiItem("🔚", "End Arrow", listOf("শেষ", "end")),
                EmojiItem("🔛", "On! Arrow", listOf("চালু", "on")),
                EmojiItem("🔜", "Soon Arrow", listOf("শীঘ্রই", "soon")),
                EmojiItem("🔝", "Top Arrow", listOf("শীর্ষ", "টপ", "top")),
                EmojiItem("✅", "Check Mark Button", listOf("ঠিক", "সফল", "টিক চিহ্ন", "check", "correct", "yes")),
                EmojiItem("☑️", "Check Box with Check", listOf("টিক বক্স", "checkbox")),
                EmojiItem("✔️", "Check Mark", listOf("সঠিক", "টিক", "check")),
                EmojiItem("❌", "Cross Mark", listOf("ভুল", "ক্রস চিহ্ন", "cross", "wrong", "no")),
                EmojiItem("❎", "Cross Mark Button", listOf("ক্রস বাটন", "cross button")),
                EmojiItem("➕", "Plus", listOf("যোগ", "প্লাস", "plus", "add")),
                EmojiItem("➖", "Minus", listOf("বিয়োগ", "মাইনাস", "minus")),
                EmojiItem("✖️", "Multiply", listOf("গুণ", "multiply")),
                EmojiItem("➗", "Divide", listOf("ভাগ", "divide")),
                EmojiItem("♾️", "Infinity", listOf("অনন্ত", "অসীম", "infinity")),
                EmojiItem("‼️", "Double Exclamation Mark", listOf("দ্বিগুণ আশ্চর্য", "exclamation")),
                EmojiItem("⁉️", "Exclamation Question Mark", listOf("বিস্ময় ও প্রশ্ন", "interrobang")),
                EmojiItem("❓", "Question Mark", listOf("প্রশ্নচিহ্ন", "জিজ্ঞাসা", "question")),
                EmojiItem("❔", "White Question Mark", listOf("সাদা প্রশ্নচিহ্ন", "question")),
                EmojiItem("❕", "White Exclamation Mark", listOf("সাদা বিস্ময়চিহ্ন", "exclamation")),
                EmojiItem("❗", "Exclamation Mark", listOf("বিস্ময়চিহ্ন", "জরুরি", "exclamation")),
                EmojiItem("™️", "Trade Mark", listOf("ট্রেডমার্ক", "trademark")),
                EmojiItem("©️", "Copyright", listOf("কপিরাইট", "copyright")),
                EmojiItem("®️", "Registered", listOf("নিবন্ধিত", "registered")),
                EmojiItem("💲", "Heavy Dollar Sign", listOf("ডলার চিহ্ন", "dollar")),
                EmojiItem("৳", "Bengali Rupee Mark", listOf("টাকা", "টাকার চিহ্ন", "বাংলাদেশি টাকা", "taka", "bdt")),
                EmojiItem("🔘", "Radio Button", listOf("রেডিও বাটন", "radio button")),
                EmojiItem("🔴", "Red Circle", listOf("লাল বৃত্ত", "red circle")),
                EmojiItem("🟠", "Orange Circle", listOf("কমলা বৃত্ত", "orange circle")),
                EmojiItem("🟡", "Yellow Circle", listOf("হলুদ বৃত্ত", "yellow circle")),
                EmojiItem("🟢", "Green Circle", listOf("সবুজ বৃত্ত", "green circle")),
                EmojiItem("🔵", "Blue Circle", listOf("নীল বৃত্ত", "blue circle")),
                EmojiItem("🟣", "Purple Circle", listOf("বেগুনি বৃত্ত", "purple circle")),
                EmojiItem("⚫", "Black Circle", listOf("কালো বৃত্ত", "black circle")),
                EmojiItem("⚪", "White Circle", listOf("সাদা বৃত্ত", "white circle")),
                EmojiItem("🟥", "Red Square", listOf("লাল চতুর্ভুজ", "red square")),
                EmojiItem("🟩", "Green Square", listOf("সবুজ চতুর্ভুজ", "green square")),
                EmojiItem("🟦", "Blue Square", listOf("নীল চতুর্ভুজ", "blue square")),
            )
        ),

        // ── 9. Flags ─────────────────────────────────────────────────────────
        EmojiCategory(
            id = "flags",
            title = "পতাকা (Flags)",
            icon = "🇧🇩",
            items = listOf(
                EmojiItem("🇧🇩", "Flag: Bangladesh", listOf("বাংলাদেশ", "জাতীয় পতাকা", "আমার সোনার বাংলা", "bangladesh", "bd", "desh")),
                EmojiItem("🇵🇸", "Flag: Palestine", listOf("ফিলিস্তিন", "গাজা", "জেরুজালেম", "palestine", "gaza")),
                EmojiItem("🇸🇦", "Flag: Saudi Arabia", listOf("সৌদি আরব", "মক্কা", "মদিনা", "saudi", "ksa")),
                EmojiItem("🇹🇷", "Flag: Turkey", listOf("তুরস্ক", "তুর্কি", "turkey")),
                EmojiItem("🇦🇪", "Flag: United Arab Emirates", listOf("সংযুক্ত আরব আমিরাত", "দুবাই", "uae", "dubai")),
                EmojiItem("🇶🇦", "Flag: Qatar", listOf("কাতার", "দোহার", "qatar")),
                EmojiItem("🇲🇾", "Flag: Malaysia", listOf("মালয়েশিয়া", "কুয়ালালামপুর", "malaysia")),
                EmojiItem("🇮🇩", "Flag: Indonesia", listOf("ইন্দোনেশিয়া", "জাকার্তা", "indonesia")),
                EmojiItem("🇮🇳", "Flag: India", listOf("ভারত", "ইন্ডিয়া", "দিল্লি", "india")),
                EmojiItem("🇵🇰", "Flag: Pakistan", listOf("পাকিস্তান", "লাহোর", "করাচি", "pakistan")),
                EmojiItem("🇳🇵", "Flag: Nepal", listOf("নেপাল", "কাঠমান্ডু", "nepal")),
                EmojiItem("🇱🇰", "Flag: Sri Lanka", listOf("শ্রীলঙ্কা", "কলম্বো", "sri lanka")),
                EmojiItem("🇲🇻", "Flag: Maldives", listOf("মালদ্বীপ", "মালে", "maldives")),
                EmojiItem("🇬🇧", "Flag: United Kingdom", listOf("যুক্তরাজ্য", "ইংল্যান্ড", "লন্ডন", "uk", "britain", "england")),
                EmojiItem("🇺🇸", "Flag: United States", listOf("যুক্তরাষ্ট্র", "আমেরিকা", "usa", "america")),
                EmojiItem("🇨🇦", "Flag: Canada", listOf("কানাডা", "টরন্টো", "canada")),
                EmojiItem("🇦🇺", "Flag: Australia", listOf("অস্ট্রেলিয়া", "সিডনি", "australia")),
                EmojiItem("🇯🇵", "Flag: Japan", listOf("জাপান", "টোকিও", "japan")),
                EmojiItem("🇰🇷", "Flag: South Korea", listOf("দক্ষিণ কোরিয়া", "সিউল", "korea")),
                EmojiItem("🇨🇳", "Flag: China", listOf("চীন", "বেইজিং", "china")),
                EmojiItem("🇩🇪", "Flag: Germany", listOf("জার্মানি", "বার্লিন", "germany")),
                EmojiItem("🇫🇷", "Flag: France", listOf("ফ্রান্স", "প্যারিস", "france")),
                EmojiItem("🇮🇹", "Flag: Italy", listOf("ইতালি", "রোম", "italy")),
                EmojiItem("🇪🇸", "Flag: Spain", listOf("স্পেন", "মাদ্রিদ", "spain")),
                EmojiItem("🇧🇷", "Flag: Brazil", listOf("ব্রাজিল", "সাম্বা", "ফুটবল", "brazil")),
                EmojiItem("🇦🇷", "Flag: Argentina", listOf("আর্জেন্টিনা", "মেসি", "ফুটবল", "argentina")),
                EmojiItem("🇵🇹", "Flag: Portugal", listOf("পর্তুগাল", "রোনালদো", "portugal")),
                EmojiItem("🇲🇦", "Flag: Morocco", listOf("মরক্কো", "রাবাত", "morocco")),
                EmojiItem("🇪🇬", "Flag: Egypt", listOf("মিশর", "কায়রো", "egypt")),
                EmojiItem("🇿🇦", "Flag: South Africa", listOf("দক্ষিণ আফ্রিকা", "south africa")),
                EmojiItem("🏁", "Chequered Flag", listOf("রেস পতাকা", "সমাপ্তি", "finish", "race")),
                EmojiItem("🚩", "Triangular Flag", listOf("লাল পতাকা", "সতর্কতা", "red flag", "warning")),
                EmojiItem("🎌", "Crossed Flags", listOf("পারস্পরিক পতাকা", "crossed flags")),
                EmojiItem("🏴‍☠️", "Pirate Flag", listOf("জলদস্যু পতাকা", "pirate flag")),
            )
        )
    )

    private val _catalogVersion = MutableStateFlow(0)
    val catalogVersion: StateFlow<Int> = _catalogVersion.asStateFlow()

    @Volatile
    private var catalogLoaded = false

    /** Flat list of all emojis for search indexing */
    @Volatile
    var allEmojis: List<EmojiItem> = categories.flatMap { it.items }
        private set

    /**
     * Loads the full Unicode 16.0 catalog (`res/raw/emoji_catalog.tsv`, 1,906 base emojis +
     * 306 with 5-tone RGI skin-tone variants), preserving all existing Bengali/English keywords.
     * Safe to call from a background thread; idempotent.
     */
    fun ensureCatalogLoaded(context: Context) {
        if (catalogLoaded) return
        synchronized(this) {
            if (catalogLoaded) return
            try {
                val tonesByBase = HashMap<String, List<String>>(512)
                val extrasByCat = HashMap<String, MutableList<EmojiItem>>(10)
                val existingBases = HashSet<String>(allEmojis.size * 2)
                for (it in allEmojis) existingBases.add(it.emoji)

                context.resources.openRawResource(R.raw.emoji_catalog).bufferedReader(Charsets.UTF_8).use { br ->
                    var line = br.readLine()
                    while (line != null) {
                        if (line.isNotEmpty() && !line.startsWith('#')) {
                            val parts = line.split('\t')
                            if (parts.size >= 3) {
                                val catId = parts[0]
                                val emoji = parts[1]
                                val name = parts[2]
                                val tones = if (parts.size >= 4 && parts[3].isNotEmpty()) {
                                    parts[3].split(',').filter { it.isNotEmpty() }
                                } else {
                                    emptyList()
                                }
                                if (tones.isNotEmpty()) {
                                    tonesByBase[emoji] = tones
                                }
                                if (emoji !in existingBases) {
                                    val kws = name.lowercase().split(' ', '-', '_').filter { it.length >= 2 }
                                    extrasByCat.getOrPut(catId) { ArrayList() }.add(
                                        EmojiItem(
                                            emoji = emoji,
                                            name = name,
                                            keywords = kws,
                                            skinTones = tones,
                                        )
                                    )
                                }
                            }
                        }
                        line = br.readLine()
                    }
                }

                val merged = categories.map { cat ->
                    val updatedExisting = cat.items.map { item ->
                        if (item.skinTones.isEmpty()) {
                            val tones = tonesByBase[item.emoji]
                            if (!tones.isNullOrEmpty()) item.copy(skinTones = tones) else item
                        } else {
                            item
                        }
                    }
                    val extras = extrasByCat[cat.id]
                    if (extras.isNullOrEmpty()) {
                        cat.copy(items = updatedExisting)
                    } else {
                        cat.copy(items = updatedExisting + extras)
                    }
                }
                categories = merged
                allEmojis = merged.flatMap { it.items }
                rebuildIndexes()
                catalogLoaded = true
                _catalogVersion.value += 1
            } catch (_: Exception) {
                // Keep static bundled list if raw catalog cannot be read.
                catalogLoaded = true
            }
        }
    }

    private fun rebuildIndexes() {
        val charSet = HashSet<String>(allEmojis.size * 2)
        val itemMap = HashMap<String, EmojiItem>(allEmojis.size * 2)
        val inv = HashMap<String, MutableList<String>>(allEmojis.size * 2)
        val searchList = ArrayList<SearchableEmoji>(allEmojis.size)
        for (item in allEmojis) {
            val glyph = item.emoji
            charSet.add(glyph)
            itemMap[glyph] = item
            for (tone in item.skinTones) {
                itemMap[tone] = item
            }
            val nameLower = item.name.lowercase()
            val kwLowers = item.keywords.map { it.lowercase() }
            searchList.add(SearchableEmoji(item, nameLower, kwLowers))
            for (kw in kwLowers) {
                val token = kw.trim()
                if (token.isNotEmpty()) {
                    val list = inv.getOrPut(token) { ArrayList(2) }
                    if (!list.contains(glyph)) list.add(glyph)
                }
            }
            for (nt in nameLower.split(" ", "_", "-")) {
                if (nt.length >= 3) {
                    val list = inv.getOrPut(nt) { ArrayList(2) }
                    if (!list.contains(glyph)) list.add(glyph)
                }
            }
        }
        for ((phonetic, synonyms) in PHONETIC_SYNONYMS) {
            val pToken = phonetic.trim().lowercase()
            val list = inv.getOrPut(pToken) { ArrayList(2) }
            for (syn in synonyms) {
                val matched = inv[syn.trim().lowercase()]
                if (matched != null) {
                    for (em in matched) {
                        if (!list.contains(em)) list.add(em)
                    }
                }
            }
        }
        allEmojiCharSet = charSet
        emojiToItemMap = itemMap
        invertedIndex = inv
        searchableEmojis = searchList
    }

    /**
     * Common phonetic Bengali (Avro/Banglish) transliteration synonyms
     * mapped to Bengali and English search tokens.
     */
    private val PHONETIC_SYNONYMS: Map<String, List<String>> = mapOf(
        "kanna" to listOf("কান্না", "cry", "tear", "sob"),
        "kade" to listOf("কান্না", "cry"),
        "hasi" to listOf("হাসি", "smile", "laugh", "grin"),
        "haste" to listOf("হাসি", "laugh"),
        "khushi" to listOf("খুশি", "আনন্দ", "happy", "joy"),
        "anondo" to listOf("আনন্দ", "খুশি", "celebrate"),
        "bhalobasha" to listOf("ভালোবাসা", "প্রেম", "love", "heart"),
        "valobasha" to listOf("ভালোবাসা", "প্রেম", "love", "heart"),
        "bhalobasi" to listOf("ভালোবাসা", "প্রেম", "love"),
        "valobasi" to listOf("ভালোবাসা", "প্রেম", "love"),
        "prem" to listOf("ভালোবাসা", "প্রেম", "love"),
        "mon" to listOf("হৃদয়", "মন", "heart"),
        "hridoy" to listOf("হৃদয়", "heart", "love"),
        "taka" to listOf("টাকা", "money", "cash", "banknote"),
        "poisa" to listOf("টাকা", "পয়সা", "coin"),
        "cha" to listOf("চা", "tea", "coffee"),
        "coffee" to listOf("চা", "কফি", "coffee"),
        "pani" to listOf("পানি", "জল", "water"),
        "jol" to listOf("পানি", "জল", "water"),
        "bristi" to listOf("বৃষ্টি", "rain", "cloud"),
        "megh" to listOf("মেঘ", "বৃষ্টি", "cloud"),
        "ful" to listOf("ফুল", "flower", "rose"),
        "rose" to listOf("গোলাপ", "ফুল", "rose"),
        "tara" to listOf("তারা", "star"),
        "chand" to listOf("চাঁদ", "moon"),
        "chad" to listOf("চাঁদ", "moon"),
        "surjo" to listOf("সূর্য", "sun"),
        "shurjo" to listOf("সূর্য", "sun"),
        "agun" to listOf("আগুন", "fire"),
        "alo" to listOf("আলো", "light", "bulb"),
        "biral" to listOf("বিড়াল", "cat"),
        "bilai" to listOf("বিড়াল", "cat"),
        "kukur" to listOf("কুকুর", "dog"),
        "pakhi" to listOf("পাখি", "bird"),
        "mach" to listOf("মাছ", "fish"),
        "gari" to listOf("গাড়ি", "car"),
        "cng" to listOf("সিএনজি", "অটোরিকশা", "rickshaw"),
        "biman" to listOf("বিমান", "airplane"),
        "ghor" to listOf("বাড়ি", "ঘর", "house"),
        "bari" to listOf("বাড়ি", "ঘর", "house"),
        "bhoot" to listOf("ভূত", "ghost"),
        "vut" to listOf("ভূত", "ghost"),
        "rag" to listOf("রাগ", "angry"),
        "ragi" to listOf("রাগ", "angry"),
        "dua" to listOf("দোয়া", "prayer"),
        "doa" to listOf("দোয়া", "prayer"),
        "namaz" to listOf("নামাজ", "মসজিদ", "prayer", "mosque"),
        "somoy" to listOf("সময়", "ঘড়ি", "clock", "time"),
        "ghori" to listOf("ঘড়ি", "সময়", "clock", "watch"),
        "khabar" to listOf("খাবার", "food"),
        "bhat" to listOf("খাবার", "ভাত", "food", "rice"),
        "biryani" to listOf("বিরিয়ানি", "খাবার", "biryani"),
        "mishti" to listOf("মিষ্টি", "sweet", "candy"),
        "mithai" to listOf("মিষ্টি", "sweet"),
        "desh" to listOf("বাংলাদেশ", "দেশ", "flag"),
        "bangladesh" to listOf("বাংলাদেশ", "পতাকা", "flag", "bd"),
        "uttsob" to listOf("উৎসব", "পার্টি", "celebrate", "party"),
        "party" to listOf("উৎসব", "পার্টি", "party"),
        "shanto" to listOf("শান্ত", "peace"),
        "shanti" to listOf("শান্তি", "peace"),
        "dhonnobad" to listOf("ধন্যবাদ", "thank", "prayer"),
        "shuvo" to listOf("শুভ", "celebrate", "party", "star"),
        "salaam" to listOf("সালাম", "prayer", "handshake"),
        "salam" to listOf("সালাম", "prayer", "handshake"),
        "bhai" to listOf("ভাই", "handshake", "friend"),
        "bondhu" to listOf("বন্ধু", "friend", "handshake"),
        "taka" to listOf("টাকা", "money", "cash"),
        "bhalo" to listOf("ভালো", "thumbs up", "smile"),
        "valo" to listOf("ভালো", "thumbs up", "smile"),
        "kharap" to listOf("খারাপ", "thumbs down", "disappointed"),
        "thik" to listOf("ঠিক", "check", "thumbs up"),
        "shukhi" to listOf("খুশি", "happy"),
        "sukhi" to listOf("খুশি", "happy"),
        "ghum" to listOf("ঘুম", "sleep"),
        "klanto" to listOf("ক্লান্ত", "tired"),
        "choshma" to listOf("চশমা", "sunglasses", "glasses"),
        "police" to listOf("পুলিশ", "police"),
        "daktar" to listOf("ডাক্তার", "doctor", "hospital"),
        "khela" to listOf("খেলা", "ফুটবল", "ক্রিকেট", "game", "sports"),
        "cricket" to listOf("ক্রিকেট", "cricket"),
        "football" to listOf("ফুটবল", "football", "soccer"),
    )

    @Volatile
    private var allEmojiCharSet: Set<String> = allEmojis.map { it.emoji }.toHashSet()

    /** Precomputed inverted index mapping search keywords directly to emoji glyphs */
    @Volatile
    private var invertedIndex: Map<String, List<String>> = run {
        val map = HashMap<String, MutableList<String>>()
        for (item in allEmojis) {
            val glyph = item.emoji
            for (kw in item.keywords) {
                val token = kw.trim().lowercase()
                if (token.isNotEmpty()) {
                    val list = map.getOrPut(token) { ArrayList(2) }
                    if (!list.contains(glyph)) list.add(glyph)
                }
            }
            val nameTokens = item.name.lowercase().split(" ", "_", "-")
            for (nt in nameTokens) {
                if (nt.length >= 3) {
                    val list = map.getOrPut(nt) { ArrayList(2) }
                    if (!list.contains(glyph)) list.add(glyph)
                }
            }
        }
        for ((phonetic, synonyms) in PHONETIC_SYNONYMS) {
            val pToken = phonetic.trim().lowercase()
            val list = map.getOrPut(pToken) { ArrayList(2) }
            for (syn in synonyms) {
                val matched = map[syn.trim().lowercase()]
                if (matched != null) {
                    for (em in matched) {
                        if (!list.contains(em)) list.add(em)
                    }
                }
            }
        }
        map
    }

    @Volatile
    private var emojiToItemMap: Map<String, EmojiItem> = run {
        val map = HashMap<String, EmojiItem>(allEmojis.size * 2)
        for (item in allEmojis) {
            map[item.emoji] = item
            for (tone in item.skinTones) {
                map[tone] = item
            }
        }
        map
    }

    /** Returns the [EmojiItem] metadata for a base or skin-toned emoji glyph, or null if not found. */
    fun findItemForEmoji(emoji: String): EmojiItem? = emojiToItemMap[emoji]

    /** Check if a given string is a recognized emoji glyph */
    fun isEmoji(str: String): Boolean {
        if (str.isEmpty()) return false
        val cp = str.codePointAt(0)
        if (cp < 0x2000) return false
        if (allEmojiCharSet.contains(str)) return true
        return (cp in 0x1F300..0x1FAFF) || (cp in 0x2600..0x27BF) || (cp in 0x1F600..0x1F64F)
    }

    /**
     * Fast sub-microsecond O(1) keyword lookup for inline candidate strip emojis.
     */
    fun findContextualEmojis(wordOrToken: String, maxCount: Int = 2): List<String> {
        val q = wordOrToken.trim().lowercase()
        if (q.length < 2) return emptyList()

        val direct = invertedIndex[q]
        if (!direct.isNullOrEmpty()) {
            return direct.take(maxCount)
        }

        val syns = PHONETIC_SYNONYMS[q]
        if (syns != null) {
            val results = mutableListOf<String>()
            for (syn in syns) {
                invertedIndex[syn.lowercase()]?.let { matched ->
                    for (em in matched) {
                        if (!results.contains(em)) {
                            results.add(em)
                            if (results.size >= maxCount) return results
                        }
                    }
                }
            }
            if (results.isNotEmpty()) return results
        }

        return emptyList()
    }

    /** Default popular emojis used as instant fallback when search query and recents are empty */
    val defaultPopularEmojis: List<String> by lazy {
        allEmojis.take(30).map { it.emoji }
    }

    private class SearchableEmoji(
        val item: EmojiItem,
        val nameLower: String,
        val kwLowers: List<String>
    )

    @Volatile
    private var searchableEmojis: List<SearchableEmoji> = allEmojis.map {
        SearchableEmoji(
            item = it,
            nameLower = it.name.lowercase(),
            kwLowers = it.keywords.map { kw -> kw.lowercase() }
        )
    }

    /**
     * Searches emojis across Bengali, English, and phonetic Avro/Banglish transliterations
     * with relevance-based scoring (exact keyword matches prioritized).
     * Zero-allocation scoring against pre-computed search metadata.
     */
    fun search(query: String): List<EmojiItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        val expandedSynonyms = PHONETIC_SYNONYMS[q] ?: emptyList()
        val allSearchTokens = (listOf(q) + expandedSynonyms).distinct()

        return searchableEmojis
            .mapIndexedNotNull { idx, se ->
                var score = 0
                val nameLower = se.nameLower
                val kwLowers = se.kwLowers

                for (token in allSearchTokens) {
                    val isPrimaryToken = (token == q)
                    val weightMultiplier = if (isPrimaryToken) 2 else 1

                    if (nameLower == token) {
                        score += 120 * weightMultiplier
                    } else if (nameLower.startsWith(token)) {
                        score += 85 * weightMultiplier
                    } else if (nameLower.contains(token)) {
                        score += 20 * weightMultiplier
                    }

                    for ((kwIdx, kw) in kwLowers.withIndex()) {
                        // Primary keywords (first 2) rank higher than trailing synonyms.
                        val primaryBoost = if (kwIdx < 2) 20 else 0
                        if (kw == token) {
                            score += (140 + primaryBoost) * weightMultiplier
                        } else if (kw.startsWith(token)) {
                            score += (100 + primaryBoost) * weightMultiplier
                        } else if (kw.contains(token)) {
                            score += 25 * weightMultiplier
                        }
                    }
                }

                if (score > 0) {
                    // Subtle tie-break toward earlier (more common) catalog entries.
                    val popularityBoost = (1000 - idx).coerceAtLeast(0) / 100
                    se.item to (score + popularityBoost)
                } else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(60)
    }
}
