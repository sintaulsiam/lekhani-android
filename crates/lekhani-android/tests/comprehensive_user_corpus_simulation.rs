use lekhani_android::{AndroidLekhaniSession, LekhaniLayoutType};

#[derive(Debug, Clone)]
pub struct TestCase {
    pub section: &'static str,
    pub input_keys: &'static str,
    pub expected: &'static str,
}

#[derive(Debug, Clone)]
pub struct SimResult {
    pub section: String,
    pub input: String,
    pub expected: String,
    pub actual_committed: String,
    pub top_candidates: Vec<String>,
    pub passed: bool,
    pub in_candidates: bool,
    pub problem_type: Option<String>,
}

#[test]
fn test_all_12_user_sections_letter_by_letter() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let test_corpus: Vec<TestCase> = vec![
        // ====================================================================
        // SECTION 1: Natural Dhaka Bangla — Casual Conversation
        // ====================================================================
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bhai",
            expected: "ভাই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shotti",
            expected: "সত্যি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kotha",
            expected: "কথা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bolte",
            expected: "বলতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ki",
            expected: "কী",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ei",
            expected: "এই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shohore",
            expected: "শহরে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ekhon",
            expected: "এখন",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tike",
            expected: "টিকে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "thakatai",
            expected: "থাকাটাই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ekta",
            expected: "একটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bishal",
            expected: "বিশাল",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "challenge",
            expected: "challenge",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shokale",
            expected: "সকালে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ghum",
            expected: "ঘুম",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "theke",
            expected: "থেকে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "uthe",
            expected: "উঠে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bas",
            expected: "বাস",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "dhorte",
            expected: "ধরতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "gele",
            expected: "গেলে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "mone",
            expected: "মনে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "hoy",
            expected: "হয়",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ajke",
            expected: "আজকে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ar",
            expected: "আর",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "varsity-te",
            expected: "ভার্সিটিতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jawar",
            expected: "যাওয়ার",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "dorkar",
            expected: "দরকার",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "nai",
            expected: "নাই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bashay",
            expected: "বাসায়",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "boshe",
            expected: "বসে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "online-e",
            expected: "অনলাইনে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "class",
            expected: "ক্লাস",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "korlei",
            expected: "করলেই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kintu",
            expected: "কিন্তু",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "net-er",
            expected: "নেটের",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "je",
            expected: "যে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "obostha",
            expected: "অবস্থা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tate",
            expected: "তাতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "sir",
            expected: "স্যার",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "poray",
            expected: "পড়ায়",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ami",
            expected: "আমি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bujhi",
            expected: "বুঝি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "allah-i",
            expected: "আল্লাহই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jane",
            expected: "জানে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tar",
            expected: "তার",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "opor",
            expected: "ওপর",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "assignment",
            expected: "অ্যাসাইনমেন্ট",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "presentation",
            expected: "প্রেজেন্টেশন",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "quiz",
            expected: "কুইজ",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "lab",
            expected: "ল্যাব",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "report",
            expected: "রিপোর্ট",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shob",
            expected: "সব",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "eksathe",
            expected: "একসাথে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "joma",
            expected: "জমা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "dite",
            expected: "দিতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shesh",
            expected: "শেষ",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "korte",
            expected: "করতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "na",
            expected: "না",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kortei",
            expected: "করতেই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "arekta",
            expected: "আরেকটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "hajir",
            expected: "হাজির",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "majhe",
            expected: "মাঝে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "amra",
            expected: "আমরা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ashole",
            expected: "আসলে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "porashona",
            expected: "পড়াশোনা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "korchi",
            expected: "করছি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "naki",
            expected: "নাকি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "deadline-er",
            expected: "deadline-এর",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "pechone",
            expected: "পেছনে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jibonta",
            expected: "জীবনটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "douraye",
            expected: "দৌড়াইয়া",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "beracchi",
            expected: "বেড়াচ্ছি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bondhura",
            expected: "বন্ধুরা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "abar",
            expected: "আবার",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bole",
            expected: "বলে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "dost",
            expected: "দোস্ত",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "eto",
            expected: "এত",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tension",
            expected: "tension",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "nis",
            expected: "নিস",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "chill",
            expected: "chill",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kor",
            expected: "কর",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "korbo",
            expected: "করব",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kibhabe",
            expected: "কীভাবে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "CGPA",
            expected: "CGPA",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "thik",
            expected: "ঠিক",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "rakhte",
            expected: "রাখতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "hobe",
            expected: "হবে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "coding",
            expected: "coding",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shikhte",
            expected: "শিখতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "project",
            expected: "project",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "banate",
            expected: "বানাতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "internship",
            expected: "internship",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "khujte",
            expected: "খুঁজতে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "nijer",
            expected: "নিজের",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "mental",
            expected: "mental",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "peace-tao",
            expected: "peace-টাও",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "banchiye",
            expected: "বাঁচিয়ে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shobkichu",
            expected: "সবকিছু",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "possible",
            expected: "possible",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tobe",
            expected: "তবে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jinish",
            expected: "জিনিস",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bujhchi",
            expected: "বুঝছি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shudhu",
            expected: "শুধু",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "besto",
            expected: "ব্যস্ত",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "thaklei",
            expected: "থাকলেই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "productive",
            expected: "productive",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "hawa",
            expected: "হওয়া",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jay",
            expected: "যায়",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shomoy",
            expected: "সময়",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "sharadin",
            expected: "সারাদিন",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "khatakhatni",
            expected: "খাটাখাটনি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "koreo",
            expected: "করেও",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ashol",
            expected: "আসল",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kajta",
            expected: "কাজটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "karon",
            expected: "কারণ",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "konta",
            expected: "কোনটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "age",
            expected: "আগে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "setai",
            expected: "সেটাই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "pari",
            expected: "পারি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "tai",
            expected: "তাই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "cheshta",
            expected: "চেষ্টা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kori",
            expected: "করি",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ojotha",
            expected: "অযথা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "overthinking",
            expected: "overthinking",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kore",
            expected: "করে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kajgulo",
            expected: "কাজগুলো",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "choto",
            expected: "ছোট",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bhage",
            expected: "ভাগে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bhag",
            expected: "ভাগ",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jeta",
            expected: "যেটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "shombhob",
            expected: "সম্ভব",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "ajkei",
            expected: "আজকেই",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bakita",
            expected: "বাকিটা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "niye",
            expected: "নিয়ে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "kalke",
            expected: "কালকে",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "bosha",
            expected: "বসা",
        },
        TestCase {
            section: "Sec 1: Casual",
            input_keys: "jabe",
            expected: "যাবে",
        },
        // ====================================================================
        // SECTION 2: ঢাকাইয়া ও শহুরে কথ্য ভাষা (Dhakaiya / Urban Colloquial)
        // ====================================================================
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "miya",
            expected: "মিয়া",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "koi",
            expected: "কই",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "jaitasen",
            expected: "যাইতাছেন",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "rastaghater",
            expected: "রাস্তাঘাটের",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "gari",
            expected: "গাড়ি",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "niya",
            expected: "নিয়া",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "bair",
            expected: "বাইর",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "hoilei",
            expected: "হইলেই",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "matha",
            expected: "মাথা",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "gorom",
            expected: "গরম",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "hoiya",
            expected: "হইয়া",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "ek",
            expected: "এক",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "ghontar",
            expected: "ঘণ্টার",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "rasta",
            expected: "রাস্তা",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "tin",
            expected: "তিন",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "ghontay-o",
            expected: "ঘণ্টায়ও",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "par",
            expected: "পার",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "haon",
            expected: "হওন",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "moddhe",
            expected: "মধ্যে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "keu",
            expected: "কেউ",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "shamne",
            expected: "সামনে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "atkaya",
            expected: "আটকায়া",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "rakhse",
            expected: "রাখছে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "horn",
            expected: "হর্ন",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "bajaitese",
            expected: "বাজাইতেছে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "emonbhabe",
            expected: "এমনভাবে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "majkhane",
            expected: "মাঝখানে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "darraya",
            expected: "দাঁড়ায়া",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "ache",
            expected: "আছে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "jeno",
            expected: "যেন",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "rastata",
            expected: "রাস্তাটা",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "baper",
            expected: "বাপের",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "shompotti",
            expected: "সম্পত্তি",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "thakte",
            expected: "থাকতে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "hoile",
            expected: "হইলে",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "dhoirjo",
            expected: "ধৈর্য",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "hoibo",
            expected: "হইব",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "protidini",
            expected: "প্রতিদিনই",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "mejaj",
            expected: "মেজাজ",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "kharap",
            expected: "খারাপ",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "koira",
            expected: "কইরা",
        },
        TestCase {
            section: "Sec 2: Dhakaiya",
            input_keys: "firte",
            expected: "ফিরতে",
        },
        // ====================================================================
        // SECTION 3: নোয়াখালী অঞ্চলের কথ্য রূপ (Noakhali Dialect)
        // ====================================================================
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "tui",
            expected: "তুই",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "hunchos",
            expected: "হুনছস",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "hey",
            expected: "হেয়",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "aijka",
            expected: "আইজকা",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "amago",
            expected: "আমাগো",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "barit",
            expected: "বাড়িত",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "aibo",
            expected: "আইব",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "to",
            expected: "তো",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "here",
            expected: "হেরে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "koisilam",
            expected: "কইছিলাম",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "paile",
            expected: "পাইলে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "ais",
            expected: "আইস",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "he",
            expected: "হে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "shotti shotti",
            expected: "সত্যি সত্যি",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "eida",
            expected: "এইডা",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "bhabi",
            expected: "ভাবি",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "ammay",
            expected: "আম্মায়",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "shokal",
            expected: "সকাল",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "thaikka",
            expected: "থাইক্কা",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "rannabanna",
            expected: "রান্নাবান্না",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "shuru",
            expected: "শুরু",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "korse",
            expected: "করছে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "koy",
            expected: "কয়",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "mehman",
            expected: "মেহমান",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "aile",
            expected: "আইলে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "khali",
            expected: "খালি",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "cha-biscuit",
            expected: "চা-বিস্কুট",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "diya",
            expected: "দিয়া",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "biday",
            expected: "বিদায়",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "kora",
            expected: "করা",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "ehon",
            expected: "এহন",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "jodi",
            expected: "যদি",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "pais",
            expected: "পাইস",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "taile",
            expected: "তাইলে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "ektu",
            expected: "একটু",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "agei",
            expected: "আগেই",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "ekla ekla",
            expected: "একলা একলা",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "kam",
            expected: "কাম",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "shamlaite",
            expected: "সামলাইতে",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "amar",
            expected: "আমার",
        },
        TestCase {
            section: "Sec 3: Noakhali",
            input_keys: "jan",
            expected: "জান",
        },
        // ====================================================================
        // SECTION 4: সিলেটি কথ্য রূপ (Sylheti Dialect)
        // ====================================================================
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "tumi",
            expected: "তুমি",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "kita",
            expected: "কিতা",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "korray",
            expected: "কররায়",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "jaibay",
            expected: "যাইবায়",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "ni",
            expected: "নি",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "din",
            expected: "দিন",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "oigel",
            expected: "অইগেল",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "amrar",
            expected: "আমরার",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "loge",
            expected: "লগে",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "thikmoto",
            expected: "ঠিকমতো",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "dekha-shakkhat",
            expected: "দেখা-সাক্ষাৎ",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "bhabram",
            expected: "ভাবরাম",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "shukrobare",
            expected: "শুক্রবারে",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "miliya",
            expected: "মিলিয়া",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "ekjagat",
            expected: "একজাগাত",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "boshi",
            expected: "বসি",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "golpo",
            expected: "গল্প",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "puran",
            expected: "পুরান",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "diner",
            expected: "দিনের",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "kaj",
            expected: "কাজ",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "poralekha",
            expected: "পড়ালেখা",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "loiya",
            expected: "লইয়া",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "thakle",
            expected: "থাকলে",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "oibo",
            expected: "অইব",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "nay",
            expected: "নায়",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "majhemoddhe",
            expected: "মাঝেমধ্যে",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "manushjonor",
            expected: "মানুষজনর",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "katano",
            expected: "কাটানো",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "khub",
            expected: "খুব",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "bhala",
            expected: "ভালা",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "lagto",
            expected: "লাগত",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "khobor",
            expected: "খবর",
        },
        TestCase {
            section: "Sec 4: Sylheti",
            input_keys: "diyo",
            expected: "দিয়ো",
        },
        // ====================================================================
        // SECTION 5: গ্রামবাংলার স্বাভাবিক কথ্য রীতি (Rural Colloquial)
        // ====================================================================
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "koilam",
            expected: "কইলাম",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "tarahura",
            expected: "তাড়াহুড়া",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "koiro",
            expected: "কইরো",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "jomir",
            expected: "জমির",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "kamda",
            expected: "কামডা",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "thikthak",
            expected: "ঠিকঠাক",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "koro",
            expected: "করো",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "tarpor",
            expected: "তারপর",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "bajare",
            expected: "বাজারে",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "jaio",
            expected: "যাইও",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "bristi",
            expected: "বৃষ্টি",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "namle",
            expected: "নামলে",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "rastay",
            expected: "রাস্তায়",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "cholon",
            expected: "চলন",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "kaday",
            expected: "কাদায়",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "pa",
            expected: "পা",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "pichlaiya",
            expected: "পিছলাইয়া",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "porar-o",
            expected: "পড়ারও",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "bhoy",
            expected: "ভয়",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "oi",
            expected: "ওই",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "pasher",
            expected: "পাশের",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "barir",
            expected: "বাড়ির",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "lokjon",
            expected: "লোকজন",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "tara",
            expected: "তারা",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "jhogra",
            expected: "ঝগড়া",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "lagaise",
            expected: "লাগাইছে",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "chotto",
            expected: "ছোট্ট",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "bishoy",
            expected: "বিষয়",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "baranor",
            expected: "বাড়ানোর",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "dui",
            expected: "দুই",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "pokkho",
            expected: "পক্ষ",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "thanda",
            expected: "ঠান্ডা",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "mathay",
            expected: "মাথায়",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "boisa",
            expected: "বইসা",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "koilei",
            expected: "কইলেই",
        },
        TestCase {
            section: "Sec 5: Rural",
            input_keys: "mitmat",
            expected: "মিটমাট",
        },
        // ====================================================================
        // SECTION 6: Slang & Code-switching
        // ====================================================================
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "tor",
            expected: "তোর",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "project-er",
            expected: "project-এর",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "demo",
            expected: "demo",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "dekhe",
            expected: "দেখে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "purai",
            expected: "পুরাই",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hotobak",
            expected: "হতবাক",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "bolli",
            expected: "বললি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "choltese",
            expected: "চলতেছে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "ekhono",
            expected: "এখনো",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "ready",
            expected: "ready",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "dekhi",
            expected: "দেখি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "ekdom",
            expected: "একদম",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "next-level",
            expected: "next-level",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "banay",
            expected: "বানায়",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "phelchis",
            expected: "ফেলছিস",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "boli",
            expected: "বলি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "UI",
            expected: "UI",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "jotoi",
            expected: "যতই",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "shundor",
            expected: "সুন্দর",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hok",
            expected: "হোক",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "backend",
            expected: "backend",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "crash",
            expected: "ক্র্যাশ",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "khay",
            expected: "খায়",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "user",
            expected: "user",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "toke",
            expected: "তোকে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "charbe",
            expected: "ছাড়বে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "loading",
            expected: "loading",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "animation-ta",
            expected: "animation-টা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "koma",
            expected: "কমা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hocche",
            expected: "হচ্ছে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "app-ta",
            expected: "অ্যাপটা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "korar",
            expected: "করার",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "cheye",
            expected: "চেয়ে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "nachanachi-i",
            expected: "নাচানাচিই",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hahaha",
            expected: "হাহাহা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "seriously",
            expected: "সিরিয়াসলি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "bolchi",
            expected: "বলছি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "error",
            expected: "error",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "handling",
            expected: "handling",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "performance",
            expected: "performance",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "optimization-e",
            expected: "optimization-এ",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "arek-tu",
            expected: "আরেকটু",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "dis",
            expected: "দিস",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "production-ready",
            expected: "production-ready",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hote",
            expected: "হতে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "pare",
            expected: "পারে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "arekta",
            expected: "আরেকটা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "beper",
            expected: "ব্যাপার",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "AI",
            expected: "AI",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "chillache",
            expected: "চিল্লাচ্ছে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "nijera",
            expected: "নিজেরা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "decent",
            expected: "decent",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "prompt-o",
            expected: "prompt-ও",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "likhte",
            expected: "লিখতে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "ChatGPT-ke",
            expected: "ChatGPT-কে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "bolbe",
            expected: "বলবে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "jonno",
            expected: "জন্য",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "world-class",
            expected: "world-class",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "app",
            expected: "app",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "banao",
            expected: "বানাও",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "output",
            expected: "output",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "eta",
            expected: "এটা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "imagination-er",
            expected: "imagination-এর",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "moto",
            expected: "মতো",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "are",
            expected: "আরে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "baba",
            expected: "বাবা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "requirements",
            expected: "requirements",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "define",
            expected: "define",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "korbi",
            expected: "করবি",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "edge",
            expected: "edge",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "case",
            expected: "case",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "explain",
            expected: "explain",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "expected",
            expected: "expected",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "behavior",
            expected: "behavior",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "moner",
            expected: "মনের",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "bujhbe",
            expected: "বুঝবে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "Technology",
            expected: "Technology",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "advanced-i",
            expected: "advanced-ই",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "problem-ta",
            expected: "problem-টা",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "thikbhabe",
            expected: "ঠিকভাবে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "dayitto",
            expected: "দায়িত্ব",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "nitei",
            expected: "নিতেই",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "assistant",
            expected: "assistant",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "hisebe",
            expected: "হিসেবে",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "bebohar",
            expected: "ব্যবহার",
        },
        TestCase {
            section: "Sec 6: Slang",
            input_keys: "magician",
            expected: "magician",
        },
        // ====================================================================
        // SECTION 7: কম্পিউটার বিজ্ঞান ও প্রযুক্তি (Academic CS & Tech)
        // ====================================================================
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "adhunik",
            expected: "আধুনিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "computer",
            expected: "কম্পিউটার",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "biggane",
            expected: "বিজ্ঞানে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prakritik",
            expected: "প্রাকৃতিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhasha",
            expected: "ভাষা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prokriyakoron",
            expected: "প্রক্রিয়াকরণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Natural",
            expected: "Natural",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Language",
            expected: "Language",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Processing",
            expected: "Processing",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ba",
            expected: "বা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "NLP",
            expected: "NLP",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "emon",
            expected: "এমন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ekti",
            expected: "একটি",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "gurutwopurno",
            expected: "গুরুত্বপূর্ণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "gobeshonakkhetro",
            expected: "গবেষণাক্ষেত্র",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "jekhane",
            expected: "যেখানে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "manusher",
            expected: "মানুষের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bebohrito",
            expected: "ব্যবহৃত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhashake",
            expected: "ভাষাকে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "computer-er",
            expected: "কম্পিউটারের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "maddhome",
            expected: "মাধ্যমে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bishleshon",
            expected: "বিশ্লেষণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bekkha",
            expected: "ব্যাখ্যা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ebong",
            expected: "এবং",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prokriyakoroner",
            expected: "প্রক্রিয়াকরণের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "upojogi",
            expected: "উপযোগী",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "tola",
            expected: "তোলা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prokriyay",
            expected: "প্রক্রিয়ায়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shobdotattwik",
            expected: "শব্দতাত্ত্বিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bakkotattwik",
            expected: "বাক্যতাত্ত্বিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "orthogoto",
            expected: "অর্থগত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "proshongonirbhor",
            expected: "প্রসঙ্গনির্ভর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ospashtota",
            expected: "অস্পষ্টতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "niroshon",
            expected: "নিরসন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "porishongkhanbhittik",
            expected: "পরিসংখ্যানভিত্তিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "modeling",
            expected: "মডেলিং",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhumika",
            expected: "ভূমিকা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "palon",
            expected: "পালন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bishesh",
            expected: "বিশেষ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bengali",
            expected: "বাংলা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhashar",
            expected: "ভাষার",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "kkhetre",
            expected: "ক্ষেত্রে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "juktakkhor",
            expected: "যুক্তাক্ষর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "karchinho",
            expected: "কারচিহ্ন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "hashanto",
            expected: "হসন্ত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nashikkodhoni",
            expected: "নাসিক্যধ্বনি",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shobder",
            expected: "শব্দের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "aoncholik",
            expected: "আঞ্চলিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "uccaron",
            expected: "উচ্চারণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ekoi",
            expected: "একই",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ekadhik",
            expected: "একাধিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "grohonjoggo",
            expected: "গ্রহণযোগ্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "banan",
            expected: "বানান",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "swongkriyo",
            expected: "স্বয়ংক্রিয়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "jotil",
            expected: "জটিল",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "tolay",
            expected: "তোলে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "phonetic",
            expected: "ফোনেটিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "keyboard-er",
            expected: "কিবোর্ডের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "uddesho",
            expected: "উদ্দেশ্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "kebol",
            expected: "কেবল",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "roman",
            expected: "রোমান",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "okkhor",
            expected: "অক্ষর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "okkhor-ke",
            expected: "অক্ষরকে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "rupantor",
            expected: "রূপান্তর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "noy",
            expected: "নয়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "borong",
            expected: "বরং",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bebohar-karir",
            expected: "ব্যবহারকারীর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "obhipray",
            expected: "অভিপ্রায়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "purboborti",
            expected: "পূর্ববর্তী",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bakker",
            expected: "বাক্যের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "proshongo",
            expected: "প্রসঙ্গ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shombhabbo",
            expected: "সম্ভাব্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "poroborti",
            expected: "পরবর্তী",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bibechona",
            expected: "বিবেচনা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "jothajotho",
            expected: "যথাযথ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prarthi",
            expected: "প্রার্থী",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nirbachon",
            expected: "নির্বাচন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "udahoronsworup",
            expected: "উদাহরণস্বরূপ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "english",
            expected: "ইংরেজি",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "lekhen",
            expected: "লেখেন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "system-ke",
            expected: "সিস্টেমকে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "banangulor",
            expected: "বানানগুলোর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "parthokko",
            expected: "পার্থক্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nirnoy",
            expected: "নির্ণয়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "rule-based",
            expected: "rule-based",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "transliteration",
            expected: "transliteration",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "obhidhanbhittik",
            expected: "অভিধানভিত্তিক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "candidate",
            expected: "candidate",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "generation",
            expected: "generation",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "probabilistic",
            expected: "probabilistic",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ranking",
            expected: "ranking",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "context-aware",
            expected: "context-aware",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "language",
            expected: "language",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "modeling",
            expected: "modeling",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ekotre",
            expected: "একত্রে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "otirikto",
            expected: "অতিরিক্ত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "autocorrection",
            expected: "autocorrection",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shadhinota",
            expected: "স্বাধীনতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shadhinotake",
            expected: "স্বাধীনতাকে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "badhagrosto",
            expected: "বাধাগ্রস্ত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "fole",
            expected: "ফলে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shothikota",
            expected: "সঠিকতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "protikriyar",
            expected: "প্রতিক্রিয়ার",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "goti",
            expected: "গতি",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "purbanumanjoggot",
            expected: "পূর্বানুমানযোগ্যতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "niyontroner",
            expected: "নিয়ন্ত্রণের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "karyokor",
            expected: "কার্যকর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhorshammo",
            expected: "ভারসাম্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "protishtha",
            expected: "প্রতিষ্ঠা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "aboshshok",
            expected: "আবশ্যক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "onnodike",
            expected: "অন্যদিকে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "porikkhamulok",
            expected: "পরীক্ষামূলক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "mullayoner",
            expected: "মূল্যায়নের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shadharon",
            expected: "সাধারণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bakko",
            expected: "বাক্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "prokrit",
            expected: "প্রকৃত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shokkhomota",
            expected: "সক্ষমতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nirbhorjoggo",
            expected: "নির্ভরযোগ্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nirbhorjoggobhabe",
            expected: "নির্ভরযোগ্যভাবে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "nirdharon",
            expected: "নির্ধারণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "dirgho",
            expected: "দীর্ঘ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "birol",
            expected: "বিরল",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "projuktigoto",
            expected: "প্রযুক্তিগত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "poribhasha",
            expected: "পরিভাষা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "kothyo",
            expected: "কথ্য",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "icchakrito",
            expected: "ইচ্ছাকৃত",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bananbhed",
            expected: "বানানভেদ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shongkha",
            expected: "সংখ্যা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "tarikh",
            expected: "তারিখ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "biramchinho",
            expected: "বিরামচিহ্ন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "mishro",
            expected: "মিশ্র",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "boicitromoy",
            expected: "বৈচিত্র্যময়",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "test",
            expected: "test",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "corpus",
            expected: "corpus",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "toiri",
            expected: "তৈরি",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "proyojon",
            expected: "প্রয়োজন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Character",
            expected: "Character",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Error",
            expected: "Error",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Rate",
            expected: "Rate",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "CER",
            expected: "CER",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "Word",
            expected: "Word",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "WER",
            expected: "WER",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "keystroke",
            expected: "keystroke",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "efficiency",
            expected: "efficiency",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "suggestion",
            expected: "suggestion",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "acceptance",
            expected: "acceptance",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "rate",
            expected: "rate",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "end-to-end",
            expected: "end-to-end",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "latency-er",
            expected: "latency-এর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "porimapok",
            expected: "পরিমাপক",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "karyokarita",
            expected: "কার্যকারিতা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "mullayon",
            expected: "মূল্যায়ন",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shonge",
            expected: "সঙ্গে",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bhul",
            expected: "ভুল",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "shongshodhoner",
            expected: "সংশোধনের",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "dictionary",
            expected: "dictionary",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "override-er",
            expected: "override-এর",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "har",
            expected: "হার",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "bikolpo",
            expected: "বিকল্প",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "okkhunno",
            expected: "অক্ষুণ্ণ",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "rakhar",
            expected: "রাখার",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "porikkha",
            expected: "পরীক্ষা",
        },
        TestCase {
            section: "Sec 7: CS Tech",
            input_keys: "ucit",
            expected: "উচিত",
        },
        // ====================================================================
        // SECTION 8: সমাজবিজ্ঞান, দর্শন ও গবেষণা (Social Science & Philosophy)
        // ====================================================================
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "kono",
            expected: "কোনো",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shomajer",
            expected: "সমাজের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shamogrik",
            expected: "সামগ্রিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ogrogoti",
            expected: "অগ্রগতি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "mathapichu",
            expected: "মাথাপিছু",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ay",
            expected: "আয়",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "obokathamogoto",
            expected: "অবকাঠামোগত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "unnoyon",
            expected: "উন্নয়ন",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "kingba",
            expected: "কিংবা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "udbhaboner",
            expected: "উদ্ভাবনের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "poriman",
            expected: "পরিমাণ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "chole",
            expected: "চলে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shamajik",
            expected: "সামাজিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "nabbichar",
            expected: "ন্যায়বিচার",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "protishthanik",
            expected: "প্রাতিষ্ঠানিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "swocchota",
            expected: "স্বচ্ছতা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shangskritik",
            expected: "সাংস্কৃতিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bohutwobad",
            expected: "বহুত্ববাদ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ggancorcar",
            expected: "জ্ঞানচর্চার",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shompoder",
            expected: "সম্পদের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shushom",
            expected: "সুষম",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bonton",
            expected: "বণ্টন",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bontoner",
            expected: "বণ্টনের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shoman",
            expected: "সমান",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "gurutwer",
            expected: "গুরুত্বের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "unnoyoner",
            expected: "উন্নয়নের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "procolito",
            expected: "প্রচলিত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "dharonay",
            expected: "ধারণায়",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "orthonoitik",
            expected: "অর্থনৈতিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "probriddhi",
            expected: "প্রবৃদ্ধি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "probriddhike",
            expected: "প্রবৃদ্ধিকে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "churanto",
            expected: "চূড়ান্ত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shafoller",
            expected: "সাফল্যের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "nirdeshok",
            expected: "নির্দেশক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "uposthapon",
            expected: "উপস্থাপন",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ochoco",
            expected: "অথচ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bastobota",
            expected: "বাস্তবতা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shufol",
            expected: "সুফল",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bibhinno",
            expected: "বিভিন্ন",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "sreni",
            expected: "শ্রেণি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "pesha",
            expected: "পেশা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "oncoler",
            expected: "অঞ্চলের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shomanbhabe",
            expected: "সমানভাবে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bontito",
            expected: " বণ্টিত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "boishommo",
            expected: "বৈষম্য",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "aro",
            expected: "আরও",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "tibro",
            expected: "তীব্র",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shutorang",
            expected: "সুতরাং",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bohumatrik",
            expected: "বহুমাত্রিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "prokriya",
            expected: "প্রক্রিয়া",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bujha",
            expected: "বোঝা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "joruri",
            expected: "জরুরি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "pashapashi",
            expected: "পাশাপাশি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "manobik",
            expected: "মানবিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "morjada",
            expected: "মর্যাদা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ontorbhukti",
            expected: "অন্তর্ভুক্তি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shiddhanto",
            expected: "সিদ্ধান্ত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "grohone",
            expected: "গ্রহণে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "nagoriker",
            expected: "নাগরিকের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ongshogrohon",
            expected: "অংশগ্রহণ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ongshogrohono",
            expected: "অংশগ্রহণও",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bibeccyo",
            expected: "বিবেচ্য",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "ggantattwik",
            expected: "জ্ঞানতাত্ত্বিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "dristikon",
            expected: "দৃষ্টিকোণ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "dristikon theke",
            expected: "দৃষ্টিকোণ থেকে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "dabi",
            expected: "দাবি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "dabike",
            expected: "দাবিকে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shotto",
            expected: "সত্য",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "proman",
            expected: "প্রমাণ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "jouktik",
            expected: "যৌক্তিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bhitti",
            expected: "ভিত্তি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "poddhotigoto",
            expected: "পদ্ধতিগত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shimaboddhota",
            expected: "সীমাবদ্ধতা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "jachai",
            expected: "যাচাই",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "gobeshonay",
            expected: "গবেষণায়",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "correlation",
            expected: "correlation",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "causation-er",
            expected: "causation-এর",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "duti",
            expected: "দুটি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "choloker",
            expected: "চলকের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shomporko",
            expected: "সম্পর্ক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "pawa",
            expected: "পাওয়া",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "gelei",
            expected: "গেলেই",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "onnotir",
            expected: "অন্যটির",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "prottokkho",
            expected: "প্রত্যক্ষ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "promanito",
            expected: "প্রমাণিত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "nomuna",
            expected: "নমুনা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "pokkhopat",
            expected: "পক্ষপাত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "porimaper",
            expected: "পরিমাপের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "truti",
            expected: "ত্রুটি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "confounding",
            expected: "confounding",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "variables",
            expected: "variables",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "gobeshoker",
            expected: "গবেষকের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "purbodharona",
            expected: "পূর্বধারণা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "folafoler",
            expected: "ফলাফলের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "probhabito",
            expected: "প্রভাবিত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "e karone",
            expected: "এ কারণে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "swoccho",
            expected: "স্বচ্ছ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "gobeshona-poddhoti",
            expected: "গবেষণা-পদ্ধতি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "punorutpadonjoggo",
            expected: "পুনরুৎপাদনযোগ্য",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "tottho-upatto",
            expected: "তথ্য-উপাত্ত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "boigganik",
            expected: "বৈজ্ঞানিক",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shiddhanter",
            expected: "সিদ্ধান্তের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "bishwasjoggot",
            expected: "বিশ্বাসযোগ্যতা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "briddhi",
            expected: "বৃদ্ধি",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "totto",
            expected: "তত্ত্ব",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "tottoke",
            expected: "তত্ত্বকে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "proshnotito",
            expected: "প্রশ্নাতীত",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "notun",
            expected: "নতুন",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "promaner",
            expected: "প্রমাণের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "aloke",
            expected: "আলোকে",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "punormullayoner",
            expected: "পুনর্মূল্যায়নের",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shujog",
            expected: "সুযোগ",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "rakha",
            expected: "রাখা",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "oporihorjo",
            expected: "অপরিহার্য",
        },
        TestCase {
            section: "Sec 8: Social Sci",
            input_keys: "shorto",
            expected: "শর্ত",
        },
        // ====================================================================
        // SECTION 9: বানানের বিকল্প ও দ্বিধা (Spelling Alternatives & Dilemmas)
        // ====================================================================
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "korlo",
            expected: "করল",
        }, // or করলো
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "porlo",
            expected: "পড়ল",
        }, // or পড়লো
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "dhorlo",
            expected: "ধরল",
        }, // or ধরলো
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "bollo",
            expected: "বলল",
        }, // or বললো
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "koreche",
            expected: "করেছে",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "korse",
            expected: "করসে",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "kortechis",
            expected: "করতেছিস",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "achis",
            expected: "আছিস",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "jacchi",
            expected: "যাচ্ছি",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "jaitesi",
            expected: "যাইতেছি",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "jaitasi",
            expected: "যাইতাছি",
        },
        TestCase {
            section: "Sec 9: Dilemma",
            input_keys: "jaitasi na",
            expected: "যাইতাছি না",
        },
        // ====================================================================
        // SECTION 10: দীর্ঘ, জটিল ও মিশ্র লিপির Stress Test
        // ====================================================================
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "2026",
            expected: "২০২৬",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "11",
            expected: "১১",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "october",
            expected: "অক্টোবর",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "bikel",
            expected: "বিকেল",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "4ta",
            expected: "৪টা",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "35",
            expected: "৩৫",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "minute-e",
            expected: "মিনিটে",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "gobeshona-dolti",
            expected: "গবেষণা-দলটি",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "tader",
            expected: "তাদের",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "protibedon",
            expected: "প্রতিবেদন",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "prokash",
            expected: "প্রকাশ",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "protibedone",
            expected: "প্রতিবেদনে",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "1250",
            expected: "১,২৫০",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "jon",
            expected: "জন",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "ongshogrohonkarir",
            expected: "অংশগ্রহণকারীর",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "kach",
            expected: "কাছ",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "shonggrito",
            expected: "সংগৃহীত",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "48750ti",
            expected: "৪৮,৭৫০টি",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "dekha",
            expected: "দেখা",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "geche",
            expected: "গেছে",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "beboharer",
            expected: "ব্যবহারের",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "kichu",
            expected: "কিছু",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "typing-er",
            expected: "টাইপিংয়ের",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "peleo",
            expected: "পেলেও",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "bektonam",
            expected: "ব্যক্তিনাম",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "prodorshoner",
            expected: "প্রদর্শনের",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "ullekhjoggo",
            expected: "উল্লেখযোগ্য",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "gobeshokera",
            expected: "গবেষকেরা",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "ullekh",
            expected: "উল্লেখ",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "koren",
            expected: "করেন",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "95%",
            expected: "৯৫%",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "confidence",
            expected: "confidence",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "interval",
            expected: "interval",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "0.05",
            expected: "০.০৫",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "significance",
            expected: "significance",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "level",
            expected: "level",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "baseline",
            expected: "baseline",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "model-er",
            expected: "model-এর",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "tulona",
            expected: "তুলনা",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "chara",
            expected: "ছাড়া",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "poddhotike",
            expected: "পদ্ধতিকে",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "shorboccho",
            expected: "সর্বোত্তম",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "shomicin",
            expected: "সমীচীন",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "bisheshoto",
            expected: "বিশেষত",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "training",
            expected: "training",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "corpus-er",
            expected: "corpus-এর",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "shadrissho",
            expected: "সাদৃশ্যপূর্ণ",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "data",
            expected: "data",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "leakage-er",
            expected: "leakage-এর",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "probhab",
            expected: "প্রভাব",
        },
        TestCase {
            section: "Sec 10: Stress",
            input_keys: "porte",
            expected: "পড়তে",
        },
        // Highly complex Sanskrit conjunct words
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "rashtrobiggan",
            expected: "রাষ্ট্রবিজ্ঞান",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "ouponibeshikotabad",
            expected: "ঔপনিবেশিকতাবাদ",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "dayittosheelota",
            expected: "দায়িত্বশীলতা",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "swotoshfurtota",
            expected: "স্বতঃস্ফূর্ততা",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "anto:bishoyok",
            expected: "আন্তঃবিষয়ক",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "bohumatrikota",
            expected: "বহুমাত্রিকতা",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "protishthanikikoron",
            expected: "প্রাতিষ্ঠানিকীকরণ",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "totthoprojuktinirbhor",
            expected: "তথ্যপ্রযুক্তিনির্ভর",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "ggantattwik",
            expected: "জ্ঞানতাত্ত্বিক",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "punorutpadonjoggot",
            expected: "পুনরুৎপাদনযোগ্যতা",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "srenibinnas",
            expected: "শ্রেণিবিন্যাস",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "lokkhobhittik",
            expected: "লক্ষ্যভিত্তিক",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "karyokaron",
            expected: "কার্যকারণ",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "boishishtoshucok",
            expected: "বৈশিষ্ট্যসূচক",
        },
        TestCase {
            section: "Sec 10: Complex Jukto",
            input_keys: "onujibbiggan",
            expected: "অণুজীববিজ্ঞান",
        },
        // Acronyms & code words
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "API",
            expected: "API",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "UTF-8",
            expected: "UTF-8",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "JSON",
            expected: "JSON",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "Rust",
            expected: "Rust",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "Kotlin",
            expected: "Kotlin",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "Jetpack",
            expected: "Jetpack",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "Compose",
            expected: "Compose",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "12.8",
            expected: "১২.৮",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "ms",
            expected: "ms",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "8500",
            expected: "৮,৫০০",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "tokens/s",
            expected: "tokens/s",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "42",
            expected: "৪২",
        },
        TestCase {
            section: "Sec 10: Code/Metrics",
            input_keys: "MB",
            expected: "MB",
        },
        // ====================================================================
        // SECTION 11: আবেগ, রসিকতা ও গল্প বলার বাংলা (Storytelling & Humor)
        // ====================================================================
        TestCase {
            section: "Sec 11: Story",
            input_keys: "janis",
            expected: "জানিস",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "chotobelay",
            expected: "ছোটবেলায়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bhor",
            expected: "ভোর",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "boro",
            expected: "বড়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "shohaj",
            expected: "সহজ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "icchamoto",
            expected: "ইচ্ছামতো",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "utbo",
            expected: "উঠব",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "jokhon",
            expected: "যখন",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "khushi",
            expected: "খুশি",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bair-e",
            expected: "বাইরে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "boshte",
            expected: "বসতে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "porikkhar",
            expected: "পরীক্ষার",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "rate",
            expected: "রাতে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "boi",
            expected: "বই",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "kannakati",
            expected: "কান্নাকাটি",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "alarm",
            expected: "অ্যালার্ম",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "baje",
            expected: "বাজে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bondho",
            expected: "বন্ধ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "panc",
            expected: "পাঁচ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "minute",
            expected: "মিনিট",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "hothat",
            expected: "হঠাৎ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "chokh",
            expected: "চোখ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "khule",
            expected: "খুলে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "shorbonash",
            expected: "সর্বনাশ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dosh",
            expected: "দশ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "baki",
            expected: "বাকি",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "konomote",
            expected: "কোনোমতে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "mukh",
            expected: "মুখ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dhuye",
            expected: "ধুয়ে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bag",
            expected: "ব্যাগ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "kandhe",
            expected: "কাঁধে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dour",
            expected: "দৌড়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "phone-ta",
            expected: "ফোনটা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "charge-e",
            expected: "চার্জে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "lagano-i",
            expected: "লাগানোই",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "roye",
            expected: "রয়ে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "tokhon",
            expected: "তখন",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "fire",
            expected: "ফিরে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "asho",
            expected: "আসো",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "nao",
            expected: "নাও",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dorjay",
            expected: "দরজায়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dariye",
            expected: "দাঁড়িয়ে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bhabo",
            expected: "ভাবো",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "chabi-ta",
            expected: "চাবিটা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "kothay",
            expected: "কোথায়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "sheshmesh",
            expected: "শেষমেশ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "pouche",
            expected: "পৌঁছে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "nijei",
            expected: "নিজেই",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "ashenni",
            expected: "আসেননি",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "disciplined",
            expected: "disciplined",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "student",
            expected: "student",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "life",
            expected: "life",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "mojar",
            expected: "মজার",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "jhamelar",
            expected: "ঝামেলার",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "muhurto",
            expected: "মুহূর্ত",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dinta",
            expected: "দিনটা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "purono",
            expected: "পুরোনো",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bondhur",
            expected: "বন্ধুর",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "ma-er",
            expected: "মায়ের",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "banano",
            expected: "বানানো",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bhat",
            expected: "ভাত",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "dal",
            expected: "ডাল",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bristir",
            expected: "বৃষ্টির",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "janalar",
            expected: "জানালার",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "pashe",
            expected: "পাশে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "cha",
            expected: "চা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "khawa",
            expected: "খাওয়া",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "atke",
            expected: "আটকে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "thaka",
            expected: "থাকা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bug",
            expected: "bug",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "obosheshe",
            expected: "অবশেষে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "fix",
            expected: "fix",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "anondo",
            expected: "আনন্দ",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "alada",
            expected: "আলাদা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "perfect",
            expected: "perfect",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "porikolpona",
            expected: "পরিকল্পনা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "bheste",
            expected: "ভেস্তে",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "oprotashito",
            expected: "অপ্রত্যাশিত",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "ghotona-i",
            expected: "ঘটনাই",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "smriti",
            expected: "স্মৃতি",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "optimization",
            expected: "optimization",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "problem",
            expected: "problem",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "thama",
            expected: "থামা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "hasha",
            expected: "হাসা",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "priyo",
            expected: "প্রিয়",
        },
        TestCase {
            section: "Sec 11: Story",
            input_keys: "manushgulor",
            expected: "মানুষগুলোর",
        },
        // ====================================================================
        // SECTION 12: অতিরিক্ত ছোট Test Cases (Specific Edge Cases)
        // ====================================================================
        // Kar and Jukto
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "krishna",
            expected: "কৃষ্ণ",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "dristibhongi",
            expected: "দৃষ্টিভঙ্গি",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "shraddha",
            expected: "শ্রদ্ধা",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "troimashik",
            expected: "ত্রৈমাসিক",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "shwastho",
            expected: "স্বাস্থ্য",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "oitsukko",
            expected: "ঔৎসুক্য",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "jyotsna",
            expected: "জ্যোৎস্না",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "mumurshu",
            expected: "মুমূর্ষু",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "rin",
            expected: "ঋণ",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "rishi",
            expected: "ঋষি",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "srishtisheel",
            expected: "সৃষ্টিশীল",
        },
        TestCase {
            section: "Sec 12: Jukto",
            input_keys: "boishwik",
            expected: "বৈশ্বিক",
        },
        // Chandrabindu vs Non-Chandrabindu
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "c^ad",
            expected: "চাঁদ",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "chan",
            expected: "চান",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "b^ash",
            expected: "বাঁশ",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "bash",
            expected: "বাস",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "h^as",
            expected: "হাঁস",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "has",
            expected: "হাস",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "sh^akh",
            expected: "শাঁখ",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "shak",
            expected: "শাক",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "ongsho",
            expected: "অংশ",
        },
        TestCase {
            section: "Sec 12: Nasal",
            input_keys: "ongso",
            expected: "অংস",
        },
        // Slang & Conversational
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "dhur",
            expected: "ধুর",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "bad",
            expected: "বাদ",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "de",
            expected: "দে",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "bolis",
            expected: "বলিস",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "fatamati",
            expected: "ফাটাফাটি",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "hoyeche",
            expected: "হয়েছে",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "beparta",
            expected: "ব্যাপারটা",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "serious",
            expected: "সিরিয়াস",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "kemne",
            expected: "কেমনে",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "hoilo",
            expected: "হইল",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "kichui",
            expected: "কিছুই",
        },
        TestCase {
            section: "Sec 12: Slang",
            input_keys: "bujhlam",
            expected: "বুঝলাম",
        },
        // Code Switching Mixed
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "function-ta",
            expected: "function-টা",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "asynchronous",
            expected: "asynchronous",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "keno",
            expected: "কেন",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "deployment",
            expected: "deployment",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "postpone",
            expected: "postpone",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "doya",
            expected: "দয়া",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "response-ta",
            expected: "response-টা",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "validate",
            expected: "validate",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "bug-ta",
            expected: "bug-টা",
        },
        TestCase {
            section: "Sec 12: Code-Mix",
            input_keys: "reproduce",
            expected: "reproduce",
        },
    ];

    println!("\n================================================================================");
    println!("  RUNNING COMPREHENSIVE LETTER-BY-LETTER SIMULATION OVER ALL 12 USER SECTIONS   ");
    println!("  Total Cases: {}", test_corpus.len());
    println!("================================================================================\n");

    let mut results: Vec<SimResult> = Vec::new();
    let mut passed_count = 0;
    let mut in_cands_count = 0;

    for tc in &test_corpus {
        session.reset();

        // 1. Type letter-by-letter into the live session
        for ch in tc.input_keys.chars() {
            session.process_key(ch.to_string()).unwrap();
        }

        // 2. Spacebar commit
        let res = session.handle_space().unwrap();
        let committed = res.commit_text.unwrap_or_default().trim().to_string();

        let norm_committed = lekhani_android::probaho::nfc_normalize(&committed);
        let norm_expected = lekhani_android::probaho::nfc_normalize(tc.expected);

        // Check if exact match or acceptable candidate
        let is_exact = norm_committed == norm_expected;
        let is_in_cands = is_exact
            || res
                .candidates
                .iter()
                .any(|c| lekhani_android::probaho::nfc_normalize(c) == norm_expected);

        if is_exact {
            passed_count += 1;
        }
        if is_in_cands {
            in_cands_count += 1;
        }

        let problem_type = if is_exact {
            None
        } else if is_in_cands {
            Some("Secondary Candidate (Not Slot 0)".to_string())
        } else {
            Some("Missing Candidate / Transliteration Mismatch".to_string())
        };

        results.push(SimResult {
            section: tc.section.to_string(),
            input: tc.input_keys.to_string(),
            expected: tc.expected.to_string(),
            actual_committed: committed,
            top_candidates: res.candidates.clone(),
            passed: is_exact,
            in_candidates: is_in_cands,
            problem_type,
        });
    }

    let total = test_corpus.len();
    println!("--------------------------------------------------------------------------------");
    println!("SIMULATION SUMMARY:");
    println!(
        "  Exact Slot #0 Pass Rate:     {}/{} ({:.1}%)",
        passed_count,
        total,
        (passed_count as f64 / total as f64) * 100.0
    );
    println!(
        "  Surfaced in Strip Pass Rate: {}/{} ({:.1}%)",
        in_cands_count,
        total,
        (in_cands_count as f64 / total as f64) * 100.0
    );
    println!("--------------------------------------------------------------------------------\n");

    let failures: Vec<&SimResult> = results.iter().filter(|r| !r.passed).collect();
    if !failures.is_empty() {
        println!(
            "IDENTIFIED DISCREPANCIES & ISSUES (Total: {}):",
            failures.len()
        );
        for (i, f) in failures.iter().enumerate() {
            println!(
                "  [{}] [{}] Key: '{}' -> Got: '{}' | Expected: '{}' | Issue: {} | Candidates: {:?}",
                i + 1,
                f.section,
                f.input,
                f.actual_committed,
                f.expected,
                f.problem_type.as_deref().unwrap_or(""),
                f.top_candidates
            );
        }
    } else {
        println!("ALL CASES COMMITTED EXACTLY AS EXPECTED!");
    }
}

#[test]
fn test_detailed_intermediate_states_tracer() {
    let session = AndroidLekhaniSession::new();
    session.set_layout(LekhaniLayoutType::Avro);

    let test_words = [
        ("bhai", "ভাই"),
        ("shotti", "সত্যি"),
        ("challenge", "challenge"),
        ("varsity-te", "ভার্সিটিতে"),
        ("douraye", "দৌড়াইয়া"),
        ("jawar", "যাওয়ার"),
        ("khujte", "খুঁজতে"),
        ("hunchos", "হুনছস"),
        ("korray", "কররায়"),
        ("kamda", "কামডা"),
        ("krishna", "কৃষ্ণ"),
        ("swotoshfurtota", "স্বতঃস্ফূর্ততা"),
        ("2026", "২০২৬"),
        ("4ta", "৪টা"),
        ("antorjatik", "আন্তর্জাতিক"),
        ("kingkortobbobimurh", "কিংকর্তব্যবিমূঢ়"),
    ];

    println!("\n================================================================================");
    println!("     DETAILED KEYSTROKE-BY-KEYSTROKE INTERMEDIATE STATE TRACER                  ");
    println!("================================================================================\n");

    for (word, expected) in test_words {
        session.reset();
        println!("--- Input: '{}' (Target: '{}') ---", word, expected);
        for (idx, ch) in word.chars().enumerate() {
            let res = session.process_key(ch.to_string()).unwrap();
            let top_3: Vec<&str> = res.candidates.iter().take(3).map(|s| s.as_str()).collect();
            println!(
                "  Step {:2} ['{}']: Preedit='{}' | Candidates={:?}",
                idx + 1,
                ch,
                res.preedit,
                top_3
            );
        }
        let space_res = session.handle_space().unwrap();
        let actual = space_res.commit_text.as_deref().unwrap_or("").trim();
        let matches = lekhani_android::probaho::nfc_normalize(actual)
            == lekhani_android::probaho::nfc_normalize(expected);
        println!(
            "  Spacebar Commit: '{}' (Matches Expected? {})\n",
            actual, matches
        );
    }
}
