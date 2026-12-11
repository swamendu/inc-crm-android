package com.swamendu.incrm

/**
 * Four languages, one table. Column order:
 *   0 English · 1 Odia script · 2 Odia in Latin script · 3 Hindi in Latin script
 * Missing translations fall back to English.
 */
enum class Lang(val code: String, val label: String, val col: Int) {
    EN("en", "English", 0),
    OR("or", "ଓଡ଼ିଆ", 1),
    ORR("orr", "Odia (English letters)", 2),
    HI("hi", "Hindi (English letters)", 3);

    companion object {
        fun from(code: String?): Lang = entries.firstOrNull { it.code == code } ?: EN
    }
}

object S {

    /** Set once at launch so screens without a state handle can still translate. */
    var current: Lang = Lang.EN

    fun get(key: String): String = get(key, current)


    private val table: Map<String, List<String>> = linkedMapOf(
        "nav.home" to listOf("Home", "ହୋମ୍", "Ghara", "Ghar"),
        "nav.customers" to listOf("Customers", "ଗ୍ରାହକ", "Graahaka", "Grahak"),
        "nav.import" to listOf("Import", "ଇମ୍ପୋର୍ଟ", "Import", "Import"),
        "nav.settings" to listOf("Settings", "ସେଟିଂସ", "Settings", "Settings"),

        "home.today" to listOf("Today", "ଆଜି", "Aaji", "Aaj"),
        "home.insights" to listOf("Insights", "ଇନସାଇଟ୍ସ", "Insights", "Insights"),
        "home.callNext" to listOf("Call next", "ପରବର୍ତ୍ତୀ କଲ୍", "Para call", "Agla call"),

        "act.save" to listOf("Save", "ସେଭ୍", "Sebh", "Save"),
        "act.cancel" to listOf("Cancel", "କ୍ୟାନସେଲ୍", "Cancel", "Cancel"),
        "act.next" to listOf("Next", "ପରବର୍ତ୍ତୀ", "Para", "Agla"),
        "act.back" to listOf("Back", "ବ୍ୟାକ୍", "Pachha", "Peeche"),
        "act.share" to listOf("Share", "ସେୟାର୍", "Share", "Share"),
        "act.delete" to listOf("Delete", "ଡିଲିଟ୍", "Delete", "Delete"),
        "act.selectAll" to listOf("Select all", "ସବୁ ଚୟନ କରନ୍ତୁ", "Sabu chayana", "Sab chunein"),

        "f.search" to listOf("Search", "ସର୍ଚ୍ଚ", "Khoja", "Khoj"),
        "f.all" to listOf("All", "ସବୁ", "Sabu", "Sab"),
        "f.name" to listOf("Name", "ନାମ", "Naama", "Naam"),
        "f.phone" to listOf("Phone", "ଫୋନ୍", "Phon", "Phone"),
        "f.address" to listOf("Address", "ଠିକଣା", "Thikana", "Pata"),
        "f.pincode" to listOf("Pincode", "ପିନକୋଡ୍", "Pin code", "Pin code"),
        "f.district" to listOf("District", "ଜିଲ୍ଲା", "Jilla", "Zila"),
        "f.amount" to listOf("Amount", "ରାଶି", "Rashi", "Rashi"),
        "f.stage" to listOf("Stage", "ପର୍ଯ୍ୟାୟ", "Paryaya", "Stage"),
        "f.followUp" to listOf("Follow-up", "ଫଲୋ-ଅପ୍", "Follow-up", "Follow-up"),
        "f.notes" to listOf("Notes", "ନୋଟ୍ସ", "Notes", "Notes"),
        "f.dictionary" to listOf("Dictionary", "ଡିକ୍ସନାରୀ", "Dictionary", "Dictionary"),
        "f.language" to listOf("Language", "ଭାଷା", "Bhasa", "Bhasha"),
        "f.darkMode" to listOf("Dark mode", "ଡାର୍କ ମୋଡ୍", "Dark mode", "Dark mode"),
        "f.appLock" to listOf("App lock", "ଆପ୍ ଲକ୍", "App lock", "App lock"),
        "f.backup" to listOf("Backup", "ବ୍ୟାକଅପ୍", "Backup", "Backup"),
        "f.restore" to listOf("Restore", "ରିଷ୍ଟୋର୍", "Restore", "Restore"),
        "f.duplicates" to listOf("Duplicates", "ଡୁପ୍ଲିକେଟ୍ସ", "Duplicates", "Duplicates"),

        "walk.skip" to listOf("Skip", "ଛାଡ଼ିଦିଅନ୍ତୁ", "Chhadidiantu", "Chhod dein"),
        "walk.start" to listOf("Start", "ଆରମ୍ଭ", "Aarambha", "Shuru"),
        "walk.1.title" to listOf("Your customer list", "ଆପଣଙ୍କ ଗ୍ରାହକ ତାଲିକା", "Aapanka graahaka talika", "Aapki grahak list"),
        "walk.1.body" to listOf(
            "Every bill from your sales sheet, grouped by mobile number so one person is one profile.",
            "ଆପଣଙ୍କ ବିକ୍ରୟ ସିଟର ପ୍ରତ୍ୟେକ ବିଲ୍, ମୋବାଇଲ ନମ୍ବର ଅନୁସାରେ ଗୋଟିଏ ପ୍ରୋଫାଇଲ୍।",
            "Aapanka bikraya sitara pratyeka bil, mobaail nambara anusare gotie profile.",
            "Aapki sales sheet ka har bill, mobile number se ek profile."
        ),
        "walk.2.title" to listOf("Import in one tap", "ଗୋଟିଏ ଟ୍ୟାପରେ ଇମ୍ପୋର୍ଟ", "Gotie tapare import", "Ek tap mein import"),
        "walk.2.body" to listOf(
            "Choose the outlet's .xlsx file. Name, phone, address and pincode are all it needs.",
            "ଦୁକାନର .xlsx ଫାଇଲ ବାଛନ୍ତୁ। ନାମ, ଫୋନ୍, ଠିକଣା ଓ ପିନକୋଡ୍ ଯଥେଷ୍ଟ।",
            "Dukanara .xlsx file bachantu. Naama, phon, thikana o pin code jatheshta.",
            "Dukaan ki .xlsx file chunein. Naam, phone, pata aur pin code kaafi hai."
        ),
        "walk.4.title" to listOf(
            "Business card", "ବିଜନେସ୍ କାର୍ଡ", "Business card", "Business card"
        ),
        "walk.4.body" to listOf(
            "Eight layouts, your photo and logo, a hundred typefaces. Share it on WhatsApp in one tap.",
            "ଆଠଟି ଲେଆଉଟ୍, ଆପଣଙ୍କ ଫଟୋ ଓ ଲୋଗୋ, ଶହେଟି ଫଣ୍ଟ୍। ଏକ ଟ୍ୟାପରେ ହ୍ୱାଟସ୍‌ଆପରେ ସେୟାର କରନ୍ତୁ।",
            "Aatha layout, aapanka photo o logo, shahe font. Eka tap re WhatsApp re share karantu.",
            "Aath layout, aapki photo aur logo, sau fonts. Ek tap mein WhatsApp par share karein."
        ),
        "walk.5.title" to listOf(
            "Financial health check-up", "ଆର୍ଥିକ ସ୍ୱାସ୍ଥ୍ୟ ଯାଞ୍ଚ", "Financial health check", "Financial health check-up"
        ),
        "walk.5.body" to listOf(
            "Ten questions give a score out of 50, the cover a family needs, and a certificate you can hand over.",
            "ଦଶଟି ପ୍ରଶ୍ନ ୫୦ ମଧ୍ୟରୁ ସ୍କୋର, ପରିବାରର ଆବଶ୍ୟକ କଭର ଓ ଏକ ସାର୍ଟିଫିକେଟ୍ ଦିଏ।",
            "Dasa prasna 50 madhyaru score, paribara cover o certificate dia.",
            "Das sawaal 50 mein se score, parivaar ka cover aur certificate dete hain."
        ),
        "walk.6.title" to listOf(
            "Safe and private", "ସୁରକ୍ଷିତ ଓ ବ୍ୟକ୍ତିଗତ", "Surakshita o byaktigata", "Surakshit aur niji"
        ),
        "walk.6.body" to listOf(
            "No internet is needed and nothing leaves this phone. The file is encrypted and backed up daily.",
            "ଇଣ୍ଟରନେଟ୍ ଆବଶ୍ୟକ ନାହିଁ ଏବଂ କିଛି ଫୋନ୍ ଛାଡ଼େ ନାହିଁ। ଫାଇଲ୍ ଏନକ୍ରିପ୍ଟେଡ୍ ଓ ପ୍ରତିଦିନ ବ୍ୟାକଅପ୍।",
            "Internet darkar nahin, kichi phone chhade nahin. File encrypted o pratidina backup.",
            "Internet zaroori nahi, kuch phone se bahar nahi jaata. File encrypted aur roz backup."
        ),
        "walk.3.title" to listOf("Who to call today", "ଆଜି କାହାକୁ କଲ୍", "Aaji kahaku call", "Aaj kisko call"),
        "walk.3.body" to listOf(
            "Follow-ups land on the Today tab. Call, note what happened, move to the next one.",
            "ଫଲୋ-ଅପ୍ ଆଜି ଟ୍ୟାବରେ ଆସେ। କଲ୍ କରନ୍ତୁ, ଫଳାଫଳ ଲେଖନ୍ତୁ, ପରବର୍ତ୍ତୀକୁ ଯାଆନ୍ତୁ।",
            "Follow-up aaji tabare aase. Call karantu, phalaphala lekhnantu, parabartiku jaantu.",
            "Follow-up Aaj tab mein aata hai. Call karein, result likhein, agle par jaayein."
        ),
        "d.policy" to listOf("Insurance policy", "ଇନ୍ସୁରାନ୍ସ ପଲିସି", "Insurance policy", "Insurance policy"),
        "d.timeline" to listOf("Timeline", "ଟାଇମଲାଇନ୍", "Timeline", "Timeline"),
        "d.nextFollow" to listOf("Next follow-up", "ପରବର୍ତ୍ତୀ ଫଲୋ-ଅପ୍", "Para follow-up", "Agla follow-up"),
        "d.logCall" to listOf("Log call", "କଲ୍ ଲଗ୍", "Call log", "Call log"),
        "d.source" to listOf("Source", "ଉତ୍ସ", "Utsa", "Srot"),
        "d.notScreened" to listOf(
            "Not screened yet", "ଏପର୍ଯ୍ୟନ୍ତ ସ୍କ୍ରିନ୍ କରାଯାଇନାହିଁ",
            "Screened nahin", "Screened nahin"
        ),
        "i.choose" to listOf(
            "Choose Excel file", "ଏକ୍ସେଲ୍ ଫାଇଲ୍ ବାଛନ୍ତୁ", "Excel file bachantu", "Excel file chunein"
        ),
        "i.check" to listOf(
            "Check the columns", "କଲମ୍ ଯାଞ୍ଚ କରନ୍ତୁ", "Column janch karantu", "Column jaanch karein"
        ),
        "i.preview" to listOf("Preview", "ପ୍ରିଭ୍ୟୁ", "Preview", "Preview"),
        "i.phone" to listOf("From your phone", "ଆପଣଙ୍କ ଫୋନରୁ", "Aapanka phonru", "Aapke phone se"),
        "c.howGo" to listOf("How did it go?", "ଏହା କେମିତି ହେଲା?", "Eha kemiti hela?", "Kaisa raha?"),
        "c.say" to listOf("What did they say?", "ସେମାନେ କ'ଣ କହିଲେ?", "Semane kana kahile?", "Unhone kya kaha?"),
        "c.saveNext" to listOf(
            "Save and next", "ସେଭ୍ ଏବଂ ପରବର୍ତ୍ତୀ", "Sebh o para", "Save aur agla"
        ),
        "c.skip" to listOf("Skip", "ସ୍କିପ୍", "Skip", "Skip"),
        "s.security" to listOf("Security", "ସୁରକ୍ଷା", "Suraksha", "Suraksha"),
        "s.calling" to listOf("Calling", "କଲିଂ", "Calling", "Calling"),
        "s.hygiene" to listOf("Data hygiene", "ଡାଟା ହାଇଜିନ୍", "Data hygiene", "Data hygiene"),
        "s.appearance" to listOf("Appearance", "ଆପିଅରାନ୍ସ", "Appearance", "Appearance"),
        "s.danger" to listOf("Danger zone", "ଡେଞ୍ଜର ଜୋନ୍", "Danger zone", "Danger zone"),
        "s.details" to listOf("Your details", "ଆପଣଙ୍କ ବିବରଣୀ", "Aapanka bibharani", "Aapki details"),
        "s.card" to listOf("Business card", "ବିଜନେସ୍ କାର୍ଡ", "Business card", "Business card"),
        "s.fromContacts" to listOf(
            "Import from contacts", "କଣ୍ଟାକ୍ଟରୁ ଇମ୍ପୋର୍ଟ", "Contact ru import", "Contacts se import"
        ),
        "s.addToCrm" to listOf("Add to CRM", "CRM ରେ ଯୋଡନ୍ତୁ", "CRM re yorntu", "CRM mein jodein"),
        "s.searchContacts" to listOf(
            "Search contacts", "କଣ୍ଟାକ୍ଟ ସର୍ଚ୍ଚ", "Contact search", "Contacts khojein"
        ),
        "u.cancel" to listOf("Cancel", "ବାତିଲ", "Cancel", "Cancel"),
        "u.back" to listOf("Back", "ପଛକୁ", "Pachhaku", "Peeche"),
        "u.save" to listOf("Save", "ସେଭ୍", "Sebh", "Save"),
        "u.done" to listOf("Done", "ସରିଲା", "Sarila", "Ho gaya"),
        "u.stage" to listOf("Stage", "ଷ୍ଟେଜ୍", "Stage", "Stage"),
        "u.today" to listOf("Today", "ଆଜି", "Aaji", "Aaj"),
        "u.restore" to listOf("Restore", "ପୁନରୁଦ୍ଧାର", "Punaruddhar", "Restore"),
        "u.password" to listOf("Password", "ପାସୱାର୍ଡ", "Password", "Password"),
        "u.allCustomers" to listOf("All customers", "ସମସ୍ତ ଗ୍ରାହକ", "Samasta grahaka", "Sab customers"),
        "u.wrongPassword" to listOf("Wrong password", "ଭୁଲ୍ ପାସୱାର୍ଡ", "Bhul password", "Galat password"),
        "u.undoImport" to listOf("Undo last import", "ଶେଷ ଇମ୍ପୋର୍ଟକୁ ବାତିଲ କରନ୍ତୁ", "Sesa import batal", "Pichla import undo"),
        "u.share" to listOf("Share", "ସେୟାର୍", "Share", "Share"),
        "u.shareImage" to listOf("Share image", "ଚିତ୍ର ସେୟାର୍", "Chitra share", "Image share"),
        "u.restoreBackup" to listOf("Restore from backup", "ବ୍ୟାକଅପରୁ ପୁନରୁଦ୍ଧାର", "Backup ru restore", "Backup se restore"),
        "u.duplicates" to listOf("Possible duplicates", "ସମ୍ଭାବ୍ୟ ନକଲ", "Sambhabya nakala", "Possible duplicate"),
        "u.merge" to listOf("Merge", "ମିଶ୍ରଣ", "Misrana", "Merge"),
        "u.waMessage" to listOf("WhatsApp message", "ହ୍ୱାଟସ୍‌ଆପ୍ ବାର୍ତ୍ତା", "WhatsApp barta", "WhatsApp message"),
        "u.viewCustomers" to listOf("View customers", "ଗ୍ରାହକ ଦେଖନ୍ତୁ", "Grahaka dekhnantu", "Customers dekhein"),
        "u.viewAll" to listOf("View all", "ସମସ୍ତ ଦେଖନ୍ତୁ", "Samasta dekhnantu", "Sab dekhein"),
        "u.useFingerprint" to listOf("Use fingerprint", "ଫିଙ୍ଗରପ୍ରିଣ୍ଟ ବ୍ୟବହାର କରନ୍ତୁ", "Fingerprint use", "Fingerprint use karein"),
        "u.unlock" to listOf("Unlock", "ଅନଲକ୍", "Unlock", "Unlock"),
        "u.topSpend" to listOf("Top customers by spend", "ଖର୍ଚ୍ଚ ଅନୁଯାୟୀ ଶ୍ରେଷ୍ଠ ଗ୍ରାହକ", "Kharacha anujayi srestha", "Spend se top customers"),
        "u.theme" to listOf("Theme", "ଥିମ୍", "Theme", "Theme"),
        "u.textSize" to listOf("Text size", "ଟେକ୍ସଟ୍ ଆକାର", "Text akara", "Text size"),
        "u.takePhoto" to listOf("Take photo", "ଫଟୋ ଉଠାନ୍ତୁ", "Photo uthantu", "Photo lein"),
        "u.saveCheckup" to listOf("Save check-up", "ଚେକ୍-ଅପ୍ ସେଭ୍ କରନ୍ତୁ", "Check-up sebh", "Check-up save"),
        "u.queueDone" to listOf("Queue finished", "କ୍ୟୁ ସରିଗଲା", "Queue sarigala", "Queue khatam"),
        "u.purchasedValue" to listOf("Purchased value", "କିଣାଯାଇଥିବା ମୂଲ୍ୟ", "Kiniyauthiba mulya", "Purchase value"),
        "u.valueByMonth" to listOf("Purchase value by month", "ମାସ ଅନୁଯାୟୀ କିଣାଯାଇଥିବା ମୂଲ୍ୟ", "Masa anujayi mulya", "Month-wise value"),
        "u.pipeline" to listOf("Pipeline", "ପାଇପଲାଇନ୍", "Pipeline", "Pipeline"),
        "u.view" to listOf("View", "ଦେଖନ୍ତୁ", "Dekhnantu", "Dekhein"),
        "u.photoSize" to listOf("Photo size", "ଫଟୋର ଆକାର", "Photo akara", "Photo size"),
        "u.nameSize" to listOf("Name size", "ନାମର ଆକାର", "Nama akara", "Name size"),
        "u.detailSize" to listOf("Detail text size", "ବିସ୍ତୃତ ଟେକ୍ସଟ୍ ଆକାର", "Detail text akara", "Detail text size"),
        "u.font" to listOf("Font", "ଫଣ୍ଟ", "Font", "Font"),
        "u.background" to listOf("Background", "ବ୍ୟାକଗ୍ରାଉଣ୍ଡ", "Background", "Background"),
        "u.removePhoto" to listOf("Remove photo", "ଫଟୋ ହଟାନ୍ତୁ", "Photo hatantu", "Photo hataein"),
        "u.removeLogo" to listOf("Remove logo", "ଲୋଗୋ ହଟାନ୍ତୁ", "Logo hatantu", "Logo hataein"),
        "u.resetCard" to listOf("Reset the whole card", "ସମ୍ପୂର୍ଣ୍ଣ କାର୍ଡ ରିସେଟ୍ କରନ୍ତୁ", "Sampurna card reset", "Poora card reset"),
        "u.splash" to listOf("Splash screen", "ସ୍ପ୍ଲାସ୍ ସ୍କ୍ରିନ୍", "Splash screen", "Splash screen"),
        "u.dailyQuote" to listOf("Daily quote", "ଦୈନିକ ଉଦ୍ଧୃତି", "Dainika uddhruti", "Daily quote"),
        "u.subtitle" to listOf("Subtitle under the name", "ନାମ ତଳେ ସବ୍‌ଟାଇଟଲ୍", "Nama tale subtitle", "Naam ke neeche subtitle"),
        "fhc.title" to listOf(
            "Financial health check-up", "ଆର୍ଥିକ ସ୍ୱାସ୍ଥ୍ୟ ଯାଞ୍ଚ",
            "Arthika swasthya janch", "Aarthik swasthya jaanch"
        ),
        "fhc.start" to listOf(
            "Start check-up", "ଯାଞ୍ଚ ଆରମ୍ଭ କରନ୍ତୁ",
            "Janch arambha", "Jaanch shuru"
        ),
        "fhc.score" to listOf("Score", "ସ୍କୋର୍", "Score", "Score"),
        "fhc.excellent" to listOf("Excellent", "ଉତ୍କୃଷ୍ଟ", "Utkrushta", "Utkrisht"),
        "fhc.good" to listOf("Good", "ଭଲ", "Bhala", "Achha"),
        "fhc.attention" to listOf("Needs attention", "ଧ୍ୟାନ ଆବଶ୍ୟକ", "Dhyana abashyaka", "Dhyan chahiye"),
        "fhc.screened" to listOf("Screened", "ସ୍କ୍ରିନ୍ କରାଯାଇଛି", "Screened", "Screened"),
        "fhc.notScreened" to listOf(
            "Not screened", "ସ୍କ୍ରିନ୍ କରାଯାଇନାହିଁ", "Screened nahin", "Screened nahin"
        )
    )

    fun get(key: String, lang: Lang): String {
        val row = table[key] ?: return key
        return row.getOrNull(lang.col)?.takeIf { it.isNotBlank() } ?: row[0]
    }

    /* ---------------- jargon dictionary ---------------- */
    data class Term(
        val term: List<String>,
        val simple: List<String>,
        val example: String
    )

    val dictionary: List<Term> = listOf(
        Term(
            listOf("Sum at risk", "ବିପଦରେ ଥିବା ରାଶି", "Bipadare thiba rashi", "Jokhim mein rakam"),
            listOf(
                "What the insurer actually has at stake: sum assured minus the fund value or reserves already built up.", "ବୀମାକାରୀଙ୍କ ପାଖରେ ପ୍ରକୃତରେ କ'ଣ ବାଜିରେ ଲାଗିଛି: ସୁନିଶ୍ଚିତ ରାଶି ବିଯୁକ୍ତ ପୂର୍ବରୁ ତିଆରି ହୋଇଥିବା ଫଣ୍ଡ ମୂଲ୍ୟ କିମ୍ବା ରିଜର୍ଭ।", "What the insurer actually has at stake: sum assured minus the fund value or reserves already built up.", "What the insurer actually has at stake: sum assured minus the fund value or reserves already built up."
            ),
            "₹1 Cr sum assured with ₹20 L fund value → sum at risk is ₹80 L."
        ),
        Term(
            listOf("Free-look period", "ଫ୍ରି-ଲୁକ୍ ଅବଧି", "Free-look abadhi", "Free-look avadhi"),
            listOf(
                "A window after purchase in which you can cancel and get your money back.", "କିଣିବା ପରେ ଏକ ସମୟ ଯେଉଁଥିରେ ଆପଣ ବାତିଲ କରି ନିଜର ଟଙ୍କା ଫେରସ୍ତ ପାଇପାରିବେ।", "A window after purchase in which you can cancel and get your money back.", "A window after purchase in which you can cancel and get your money back."
            ),
            "30 days for a policy bought online, 15 for one sold by an agent."
        ),
        Term(
            listOf("Grace period", "ଗ୍ରେସ୍ ଅବଧି", "Grace abadhi", "Grace avadhi"),
            listOf(
                "Days after a missed premium during which cover still stands.", "ପ୍ରିମିୟମ୍ ଦେବାରେ ବିଫଳ ହେବାର କିଛି ଦିନ ପରେ ମଧ୍ୟ କଭର୍ ଜାରି ରହେ।", "Days after a missed premium during which cover still stands.", "Days after a missed premium during which cover still stands."
            ),
            "30 days for yearly mode, 15 for monthly."
        ),
        Term(
            listOf("Revival", "ପୁନରୁଦ୍ଧାର", "Punaruddhara", "Punarjeevan"),
            listOf(
                "Restarting a lapsed policy by paying arrears, usually with interest and fresh health questions.", "ଅଦାୟ ଥିବା ଟଙ୍କା ଦେଇ ଏକ ବନ୍ଦ ହୋଇଯାଇଥିବା ପଲିସିକୁ ପୁନର୍ବାର ଆରମ୍ଭ କରିବା, ସାଧାରଣତଃ ସୁଧ ଏବଂ ନୂଆ ସ୍ୱାସ୍ଥ୍ୟ ପ୍ରଶ୍ନ ସହିତ।", "Restarting a lapsed policy by paying arrears, usually with interest and fresh health questions.", "Restarting a lapsed policy by paying arrears, usually with interest and fresh health questions."
            ),
            "Lapsed 8 months ago → pay 8 premiums plus interest to revive."
        ),
        Term(
            listOf("Surrender value", "ସମର୍ପଣ ମୂଲ୍ୟ", "Samarpana mulya", "Samarpan mulya"),
            listOf(
                "The cash you get back if you close a policy early.", "ଯଦି ଆପଣ ଏକ ପଲିସିକୁ ଶୀଘ୍ର ବନ୍ଦ କରନ୍ତି ତେବେ ଆପଣଙ୍କୁ ଫେରସ୍ତ ମିଳୁଥିବା ଟଙ୍କା।", "The cash you get back if you close a policy early.", "The cash you get back if you close a policy early."
            ),
            "A ₹1 L yearly endowment surrendered in year 3 may return about ₹60,000."
        ),
        Term(
            listOf("Paid-up value", "ପେଡ୍-ଅପ୍ ମୂଲ୍ୟ", "Paid-up mulya", "Paid-up mulya"),
            listOf(
                "A reduced cover you keep after stopping premiums on a traditional plan.", "ଏକ ପାରମ୍ପରିକ ଯୋଜନାରେ ପ୍ରିମିୟମ୍ ଦେବା ବନ୍ଦ କରିବା ପରେ ଆପଣ ରଖିଥିବା ଏକ ହ୍ରାସ ପାଇଥିବା କଭର୍।", "A reduced cover you keep after stopping premiums on a traditional plan.", "A reduced cover you keep after stopping premiums on a traditional plan."
            ),
            "2 of 10 years paid → roughly one-fifth of the original sum assured stays."
        ),
        Term(
            listOf("Policy loan", "ପଲିସି ଋଣ", "Policy rina", "Policy loan"),
            listOf(
                "Borrowing against a traditional policy, usually up to 80–90% of surrender value.", "Borrowing against a traditional policy, usually up to 80–90% of surrender value.", "Borrowing against a traditional policy, usually up to 80–90% of surrender value.", "Borrowing against a traditional policy, usually up to 80–90% of surrender value."
            ),
            "₹60,000 surrender value → loan of about ₹50,000, no credit check."
        ),
        Term(
            listOf("Section 80C", "ଧାରା 80C", "Dhara 80C", "Dhara 80C"),
            listOf(
                "The tax deduction for premiums paid, under the old regime.", "ପୁରୁଣା ବ୍ୟବସ୍ଥା ଅଧୀନରେ ଦିଆଯାଇଥିବା ପ୍ରିମିୟମ୍ ପାଇଁ ଟିକସ ରିହାତି।", "The tax deduction for premiums paid, under the old regime.", "The tax deduction for premiums paid, under the old regime."
            ),
            "₹1.5 L of premiums → up to ₹46,800 saved at the 30% slab."
        ),
        Term(
            listOf("Section 10(10D)", "ଧାରା 10(10D)", "Section 10(10D)", "Section 10(10D)"),
            listOf(
                "The rule that makes maturity and death payouts tax free, with conditions.", "ସର୍ତ୍ତ ସହିତ ମ୍ୟାଚୁରିଟି ଏବଂ ମୃତ୍ୟୁ ପେଆଉଟ୍‌କୁ ଟିକସ ମୁକ୍ତ କରୁଥିବା ନିୟମ।", "The rule that makes maturity and death payouts tax free, with conditions.", "The rule that makes maturity and death payouts tax free, with conditions."
            ),
            "₹1.5 L annual premium cap for policies issued after April 2023."
        ),
        Term(
            listOf("Claim settlement ratio", "ଦାବି ସମାଧାନ ଅନୁପାତ", "Dabi samadhana anupata", "Claim settlement anupat"),
            listOf(
                "Claims paid out of claims received in a year.", "ଏକ ବର୍ଷରେ ମିଳିଥିବା ଦାବିରୁ ଦିଆଯାଇଥିବା ଦାବି।", "Claims paid out of claims received in a year.", "Claims paid out of claims received in a year."
            ),
            "A 98.5% ratio means 98 or 99 of every 100 claims were settled."
        ),
        Term(
            listOf("Repudiation", "ପ୍ରତ୍ୟାଖ୍ୟାନ", "Pratyakhyana", "Pratyakhyan"),
            listOf(
                "A claim refused outright, usually for non-disclosure or an exclusion.", "ଏକ ଦାବି ଯାହାକୁ ସମ୍ପୂର୍ଣ୍ଣ ରୂପେ ପ୍ରତ୍ୟାଖ୍ୟାନ କରାଯାଇଛି, ସାଧାରଣତଃ ସୂଚନା ନଦେବା କିମ୍ବା ବାଦ୍ ଦେବା କାରଣରୁ।", "A claim refused outright, usually for non-disclosure or an exclusion.", "A claim refused outright, usually for non-disclosure or an exclusion."
            ),
            "Smoking suppressed at proposal → death claim repudiated."
        ),
        Term(
            listOf("Moral hazard", "ନୈତିକ ବିପଦ", "Naitika bipada", "Naitik jokhim"),
            listOf(
                "The risk that the person insured behaves differently because cover exists.", "ବୀମା କରାଯାଇଥିବା ବ୍ୟକ୍ତି କଭର୍ ଥିବାରୁ ଭିନ୍ନ ଭାବରେ ଆଚରଣ କରିବାର ଆଶଙ୍କା।", "The risk that the person insured behaves differently because cover exists.", "The risk that the person insured behaves differently because cover exists."
            ),
            "A heavily insured property left unguarded."
        ),
        Term(
            listOf("Adverse selection", "ପ୍ରତିକୂଳ ଚୟନ", "Pratikula chayana", "Pratikul chayan"),
            listOf(
                "Sicker people buying more cover than healthy ones, which insurers price for.", "ସୁସ୍ଥ ଲୋକଙ୍କ ତୁଳନାରେ ଅଧିକ ଅସୁସ୍ଥ ଲୋକ ଅଧିକ କଭର୍ କିଣିବା, ଯାହା ପାଇଁ ବୀମାକାରୀମାନେ ମୂଲ୍ୟ ନିର୍ଧାରଣ କରନ୍ତି।", "Sicker people buying more cover than healthy ones, which insurers price for.", "Sicker people buying more cover than healthy ones, which insurers price for."
            ),
            "Only those with a family history of illness apply → higher premiums."
        ),
        Term(
            listOf("Non-medical limit", "ଅଣ-ଚିକିତ୍ସା ସୀମା", "Ana-chikitsa sima", "Bina medical limit"),
            listOf(
                "The cover an insurer will issue without a medical test.", "ଏକ ମେଡିକାଲ୍ ଟେଷ୍ଟ ବିନା ବୀମାକାରୀ ଦେଉଥିବା କଭର୍।", "The cover an insurer will issue without a medical test.", "The cover an insurer will issue without a medical test."
            ),
            "₹50 L non-medical limit → ₹1 Cr needs medicals."
        ),
        Term(
            listOf("Waiver of premium", "ପ୍ରିମିୟମର ଛାଡ଼", "Premiumara chhada", "Premium ki chhoot"),
            listOf(
                "A rider that pays your future premiums if you are disabled or critically ill.", "ଏକ ରାଇଡର୍ ଯାହା ଆପଣ ଅକ୍ଷମ କିମ୍ବା ଗୁରୁତର ଅସୁସ୍ଥ ହେଲେ ଆପଣଙ୍କର ଭବିଷ୍ୟତ ପ୍ରିମିୟମ୍ ପ୍ରଦାନ କରେ।", "A rider that pays your future premiums if you are disabled or critically ill.", "A rider that pays your future premiums if you are disabled or critically ill."
            ),
            "₹4,000 a year keeps a ₹1 Cr policy alive after a disability."
        ),
        Term(
            listOf("Critical illness rider", "ଗୁରୁତର ରୋଗ ରାଇଡର୍", "Gurutara roga rider", "Gambhir bimari rider"),
            listOf(
                "A lump sum on diagnosis of a listed illness, paid while you are alive.", "ଏକ ତାଲିକାଭୁକ୍ତ ରୋଗ ଚିହ୍ନଟ ହେଲେ ମିଳୁଥିବା ଏକକାଳୀନ ରାଶି, ଯାହା ଆପଣ ଜୀବିତ ଥିବା ସମୟରେ ଦିଆଯାଏ।", "A lump sum on diagnosis of a listed illness, paid while you are alive.", "A lump sum on diagnosis of a listed illness, paid while you are alive."
            ),
            "₹10 L on cancer diagnosis, independent of hospital bills."
        ),
        Term(
            listOf("Annuitant", "ଆନ୍ୟୁଇଟାଣ୍ଟ", "Annuitant", "Annuitant"),
            listOf(
                "The person whose life the pension is based on; the annuity stops when they die.", "ଯେଉଁ ବ୍ୟକ୍ତିଙ୍କ ଜୀବନ ଉପରେ ପେନସନ୍ ଆଧାରିତ; ସେମାନଙ୍କ ମୃତ୍ୟୁ ପରେ ଆନ୍ୟୁଇଟି ବନ୍ଦ ହୋଇଯାଏ।", "The person whose life the pension is based on; the annuity stops when they die.", "The person whose life the pension is based on; the annuity stops when they die."
            ),
            "₹20 L corpus → about ₹13,000 a month for life at current rates."
        ),
        Term(
            listOf("Deferred annuity", "ସ୍ଥଗିତ ଆନ୍ୟୁଇଟି", "Sthagita annuity", "Sthagit annuity"),
            listOf(
                "You pay now and the pension starts later, letting the corpus grow.", "ଆପଣ ବର୍ତ୍ତମାନ ଦିଅନ୍ତି ଏବଂ ପେନସନ୍ ପରେ ଆରମ୍ଭ ହୁଏ, ଯାହାଦ୍ୱାରା କର୍ପସ୍ ବଢ଼ିବାକୁ ସୁଯୋଗ ପାଏ।", "You pay now and the pension starts later, letting the corpus grow.", "You pay now and the pension starts later, letting the corpus grow."
            ),
            "Pay ₹10 L at 45, start drawing at 60."
        ),
        Term(
            listOf("Persistency", "ସ୍ଥାୟୀତ୍ୱ", "Sthayitwa", "Persistency"),
            listOf(
                "The share of policies still in force after 13, 25 or 61 months. High persistency means fewer lapses and better renewal income.", "The share of policies still in force after 13, 25 or 61 months. High persistency means fewer lapses and better renewal income.", "The share of policies still in force after 13, 25 or 61 months. High persistency means fewer lapses and better renewal income.", "The share of policies still in force after 13, 25 or 61 months. High persistency means fewer lapses and better renewal income."
            ),
            "85% 13-month persistency is strong; below 70% is weak."
        ),
        Term(
            listOf("Lapse", "ଲାପ୍ସ", "Lapse", "Lapse"),
            listOf(
                "Cover ends because premiums stopped and the policy was not revived.", "ପ୍ରିମିୟମ୍ ବନ୍ଦ ହୋଇଯିବା ଏବଂ ପଲିସିକୁ ପୁନର୍ଜୀବିତ କରାଯାଇନଥିବାରୁ କଭର୍ ଶେଷ ହୋଇଯାଏ।", "Cover ends because premiums stopped and the policy was not revived.", "Cover ends because premiums stopped and the policy was not revived."
            ),
            "Stop paying a term plan → cover stops, nothing returned."
        ),
        Term(
            listOf("Proposal form", "ପ୍ରସ୍ତାବ ଫର୍ମ", "Prastaba form", "Proposal form"),
            listOf(
                "The application that legally records your health and habits. Wrong answers here are the main cause of refused claims.", "The application that legally records your health and habits. Wrong answers here are the main cause of refused claims.", "The application that legally records your health and habits. Wrong answers here are the main cause of refused claims.", "The application that legally records your health and habits. Wrong answers here are the main cause of refused claims."
            ),
            "Ticking non-smoker while smoking can void a ₹1 Cr claim."
        ),
        Term(
            listOf("Underwriting", "ଅଣ୍ଡରରାଇଟିଂ", "Underwriting", "Underwriting"),
            listOf(
                "How the insurer decides whether to accept you and on what terms.", "ବୀମାକାରୀ କିପରି ସ୍ଥିର କରନ୍ତି ଯେ ଆପଣଙ୍କୁ ଗ୍ରହଣ କରିବେ କି ନାହିଁ ଏବଂ କେଉଁ ସର୍ତ୍ତରେ।", "How the insurer decides whether to accept you and on what terms.", "How the insurer decides whether to accept you and on what terms."
            ),
            "Diabetes controlled → accepted with a 25% extra premium."
        ),
        Term(
            listOf("Assignment", "ଆସାଇନମେଣ୍ଟ", "Assignment", "Assignment"),
            listOf(
                "Legally transferring a policy's rights, often to a lender for a home loan.", "ଆଇନଗତ ଭାବରେ ଏକ ପଲିସିର ଅଧିକାର ହସ୍ତାନ୍ତର କରିବା, ପ୍ରାୟତଃ ଗୃହ ଋଣ ପାଇଁ ଋଣଦାତାଙ୍କୁ।", "Legally transferring a policy's rights, often to a lender for a home loan.", "Legally transferring a policy's rights, often to a lender for a home loan."
            ),
            "Bank takes assignment of the policy as security."
        ),
        Term(
            listOf("Nomination", "ମନୋନୟନ", "Manonayana", "Nomination"),
            listOf(
                "Naming who receives the money. Section 39.", "Naming who receives the money. Section 39.", "Naming who receives the money. Section 39.", "Naming who receives the money. Section 39."
            ),
            "A nominee gets the money without a succession certificate."
        ),
        Term(
            listOf("Money-back policy", "ମନି-ବ୍ୟାକ୍ ପଲିସି", "Money-back policy", "Money-back policy"),
            listOf(
                "Pays part of the sum assured at intervals and the rest at maturity.", "ମଚୁରିଟି ସମୟରେ ବାକି ଅଂଶ ସହିତ ବ୍ୟବଧାନରେ ସୁନିଶ୍ଚିତ ରାଶିର କିଛି ଅଂଶ ପ୍ରଦାନ କରେ।", "Pays part of the sum assured at intervals and the rest at maturity.", "Pays part of the sum assured at intervals and the rest at maturity."
            ),
            "₹10 L over 20 years → ₹2 L at years 5, 10, 15, rest at 20."
        ),
        Term(
            listOf("ULIP", "ULIP", "ULIP", "ULIP"),
            listOf(
                "Unit-linked plan: part premium buys life cover, the rest is invested in funds you choose.", "ୟୁନିଟ୍-ଲିଙ୍କଡ୍ ପ୍ଲାନ୍: ଅଂଶ ପ୍ରିମିୟମ୍ ଜୀବନ କଭର୍ କିଣେ, ବାକି ଅଂଶ ଆପଣ ବାଛିଥିବା ଫଣ୍ଡରେ ବିନିଯୋଗ କରାଯାଏ।", "Unit-linked plan: part premium buys life cover, the rest is invested in funds you choose.", "Unit-linked plan: part premium buys life cover, the rest is invested in funds you choose."
            ),
            "₹1 L premium → ₹85,000 invested after charges."
        ),
        Term(
            listOf("Whole life policy", "ସମ୍ପୂର୍ଣ୍ଣ ଜୀବନ ପଲିସି", "Sampurna jibana policy", "Poori zindagi policy"),
            listOf(
                "Covers you for your entire life, paying on death whenever it occurs.", "ଆପଣଙ୍କ ସମଗ୍ର ଜୀବନ ପାଇଁ କଭର୍ କରେ, ମୃତ୍ୟୁ କେବେ ହେଲେ ମଧ୍ୟ ପେମେଣ୍ଟ କରେ।", "Covers you for your entire life, paying on death whenever it occurs.", "Covers you for your entire life, paying on death whenever it occurs."
            ),
            "₹1 Cr cover with premiums for 20 years, payout whenever death happens."
        ),
        Term(
            listOf("Group term insurance", "ଗ୍ରୁପ୍ ଟର୍ମ ବୀମା", "Group term bima", "Group term bima"),
            listOf(
                "Cheap cover bought through an employer or association.", "ଏକ ନିଯୁକ୍ତିଦାତା କିମ୍ବା ସଙ୍ଗଠନ ମାଧ୍ୟମରେ କିଣାଯାଇଥିବା ଶସ୍ତା କଭର୍।", "Cheap cover bought through an employer or association.", "Cheap cover bought through an employer or association."
            ),
            "₹2 L group cover for a fraction of an individual premium."
        ),
        Term(
            listOf("Need analysis", "ଆବଶ୍ୟକତା ବିଶ୍ଳେଷଣ", "Abashyakata bishleshana", "Zaroorat ka hisaab"),
            listOf(
                "Working out how much cover a family actually needs before selling anything.", "କିଛି ବିକ୍ରି କରିବା ପୂର୍ବରୁ ଏକ ପରିବାରକୁ ପ୍ରକୃତରେ କେତେ କଭର୍ ଆବଶ୍ୟକ ତାହା ହିସାବ କରିବା।", "Working out how much cover a family actually needs before selling anything.", "Working out how much cover a family actually needs before selling anything."
            ),
            "₹30 L gap → recommend ₹30 L term before any savings product."
        ),
        Term(
            listOf("Life cover", "ଜୀବନ ବୀମା", "Jibana bima", "Jeevan bima"),
            listOf(
                "Money your family gets if you die. Rule of thumb: 15–20 times your yearly income.",
                "ଆପଣ ମରିଗଲେ ପରିବାରକୁ ମିଳୁଥିବା ଟଙ୍କା। ବାର୍ଷିକ ଆୟର 15–20 ଗୁଣ।",
                "Aapana marigale paribaraku miluthiba tanka. Baarshika ayara 15–20 guna.",
                "Aapki death par family ko milne wala paisa. Saalana income ka 15–20 guna."
            ),
            "Earning ₹6 L a year → cover of ₹90 L to ₹1.2 Cr."
        ),
        Term(
            listOf("Premium", "ପ୍ରିମିୟମ", "Premium", "Premium"),
            listOf(
                "The amount you pay the insurer, monthly, quarterly or yearly.",
                "ବୀମା କମ୍ପାନୀକୁ ଆପଣ ଦେଉଥିବା ଟଙ୍କା।",
                "Bima companyku aapana deuthiba tanka.",
                "Insurance company ko aap jo paisa dete hain."
            ),
            "₹25,000 a year for a ₹50 L term plan."
        ),
        Term(
            listOf("Sum assured", "ସମ ଆଶ୍ୟୋର୍ଡ", "Sum assured", "Sum assured"),
            listOf(
                "The amount the policy promises to pay when the claim happens.",
                "ପଲିସି ଦାବି ସମୟରେ ଯେଉଁ ଟଙ୍କା ଦେବାକୁ ପ୍ରତିଶ୍ରୁତି ଦିଏ।",
                "Policy daabi samayare jeu tanka debaku pratishruti dia.",
                "Policy claim par jo paisa dene ka wada karti hai."
            ),
            "A ₹50 L sum assured pays ₹50 L to the nominee."
        ),
        Term(
            listOf("Term plan", "ଟର୍ମ ପ୍ଲାନ", "Term plan", "Term plan"),
            listOf(
                "Pure protection. No money back if you survive — which is why it is cheap.",
                "କେବଳ ସୁରକ୍ଷା। ବଞ୍ଚିଲେ ଟଙ୍କା ଫେରନ୍ତା ନାହିଁ, ତେଣୁ ଶସ୍ତା।",
                "Kebala suraksha. Banchile tanka pheranta nahin, tenu shasta.",
                "Sirf protection. Bach gaye to paisa wapas nahi, isliye sasta."
            ),
            "₹1 Cr cover for roughly ₹12,000–18,000 a year at age 30."
        ),
        Term(
            listOf("Health cover", "ସ୍ୱାସ୍ଥ୍ୟ ବୀମା", "Swasthya bima", "Swasthya bima"),
            listOf(
                "Pays hospital bills. Target 8–10 times your yearly income for the family.",
                "ହସ୍ପିଟାଲ ବିଲ୍ ଦିଏ। ପରିବାର ପାଇଁ ବାର୍ଷିକ ଆୟର 8–10 ଗୁଣ।",
                "Hospital bill dia. Paribara pain baarshika ayara 8–10 guna.",
                "Hospital ka bill deta hai. Family ke liye saalana income ka 8–10 guna."
            ),
            "₹5 L family floater covers most single surgeries."
        ),
        Term(
            listOf("Emergency fund", "ଆପାତକାଳୀନ ପାଣ୍ଠି", "Aapatakalina panthi", "Emergency fund"),
            listOf(
                "3–6 months of household expenses, kept separate and liquid.",
                "3–6 ମାସର ଖର୍ଚ୍ଚ, ଅଲଗା ଓ ସହଜରେ ଉଠାଇହେବା ଭଳି।",
                "3–6 masara kharcha, alaga o sahajare uthaiheba bhali.",
                "3–6 mahine ka kharcha, alag aur turant nikalne layak."
            ),
            "₹40,000 monthly expense → keep ₹1.2–2.4 L in a sweep or liquid fund."
        ),
        Term(
            listOf("Asset allocation", "ସମ୍ପତ୍ତି ବଣ୍ଟନ", "Sampatti bantana", "Asset allocation"),
            listOf(
                "How your money is split between equity, debt, gold and cash.",
                "ଟଙ୍କା କେତେ ଇକ୍ୱିଟି, ଡେଟ୍, ସୁନା ଓ ନଗଦରେ ଅଛି।",
                "Tanka kete equity, debt, suna o nagadare achhi.",
                "Paisa kitna equity, debt, sona aur cash mein hai."
            ),
            "Age 35 → roughly 65% equity, 25% debt, 10% gold."
        ),
        Term(
            listOf("SIP", "ଏସଆଇପି", "SIP", "SIP"),
            listOf(
                "A fixed amount invested every month into a mutual fund.",
                "ପ୍ରତି ମାସ ମ୍ୟୁଚୁଆଲ ଫଣ୍ଡରେ ନିୟମିତ ନିବେଶ।",
                "Prati masa mutual fundre niyamita nibesha.",
                "Har mahine mutual fund mein fixed nivesh."
            ),
            "₹5,000 a month for 20 years at 12% ≈ ₹50 L."
        ),
        Term(
            listOf("Nominee", "ନାମାଙ୍କିତ", "Namankita", "Nominee"),
            listOf(
                "The person who receives the money if the policyholder dies.",
                "ପଲିସିଧାରୀ ମରିଗଲେ ଟଙ୍କା ପାଉଥିବା ବ୍ୟକ୍ତି।",
                "Policydhari marigale tanka pauthiba byakti.",
                "Policyholder ki death par paisa paane wala vyakti."
            ),
            "Always name the spouse, and update after a family change."
        ),
        Term(
            listOf("Rider", "ରାଇଡର", "Rider", "Rider"),
            listOf(
                "An add-on to a policy, such as critical illness or accidental death.",
                "ପଲିସି ସହ ଅତିରିକ୍ତ ସୁବିଧା, ଯେପରି କ୍ରିଟିକାଲ ଇଲନେସ।",
                "Policy saha atirikta subidha, jepari critical illness.",
                "Policy ke saath extra benefit, jaise critical illness."
            ),
            "₹10 L critical illness rider costs about ₹3,000 a year at 30."
        ),
        Term(
            listOf("Liquidity", "ତରଳତା", "Taralata", "Liquidity"),
            listOf(
                "How quickly you can turn something into cash without a loss.",
                "କ୍ଷତି ନହୋଇ ଟଙ୍କା କେତେ ଶୀଘ୍ର ମିଳିପାରିବ।",
                "Khyati naho'i tanka kete shighra milipariba.",
                "Bina nuksan paisa kitni jaldi mil sakta hai."
            ),
            "Fixed deposits are liquid; property is not."
        ),
        Term(
            listOf("Inflation", "ମୁଦ୍ରାସ୍ଫୀତି", "Mudrasphiti", "Mehangai"),
            listOf(
                "Prices rising over time, which quietly reduces what your money buys.",
                "ସମୟ ସହ ଦର ବଢ଼େ, ଫଳରେ ଟଙ୍କାର ମୂଲ୍ୟ କମେ।",
                "Samaya saha dara badhe, phalare tankara mulya kame.",
                "Samay ke saath daam badhte hain, paise ki value kam hoti hai."
            ),
            "At 6%, ₹1 L today buys what ₹56,000 buys in 10 years."
        )
    )

    fun termName(t: Term, lang: Lang): String = t.term.getOrNull(lang.col) ?: t.term[0]
    fun termSimple(t: Term, lang: Lang): String = t.simple.getOrNull(lang.col) ?: t.simple[0]
}
