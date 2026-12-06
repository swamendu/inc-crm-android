package com.swamendu.incrm

/*
 * The ten-question Financial Health Check-up, ported from the advisor's
 * scoring calculator. Scoring rules are unchanged:
 *   Yes = 5, Partial = 3, No = 0  (Q8 reversed: Yes = 0, No = 5)
 *   Q5 and Q6 may be skipped; the score is prorated over what was answered
 *   bands: >= 72% green, >= 42% amber, otherwise red
 */
data class FhcQuestion(
    val n: Int,
    val reverse: Boolean,
    val allowNa: Boolean,
    val title: List<String>,
    val q: List<String>,
    val bench: List<String>,
    val fix: List<String>
)

enum class FhcAnswer { YES, PARTIAL, NO, NA }

enum class FhcZone(val key: String) { GREEN("green"), AMBER("amber"), RED("red") }

object Fhc {

    val questions: List<FhcQuestion> = listOf(
        FhcQuestion(
            n = 1, reverse = false, allowNa = false,
            title = listOf("Life Insurance", "ଜୀବନ ବୀମା", "jibana bima", "jeevan beema"),
            q = listOf("Do you have adequate life insurance?", "ଆପଣଙ୍କ ପାଖରେ ପର୍ଯ୍ୟାପ୍ତ ଜୀବନ ବୀମା ଅଛି କି?", "aapananka paakhare paryaapta jibana bima achhi ki?", "kya aapake paas paryaapt jeevan beema hai?"),
            bench = listOf("Ideal cover: 15–20× annual income — ₹10L income → ₹1.5–2 Cr", "ଆଦର୍ଶ କଭର୍: ବାର୍ଷିକ ଆୟର 15–20× — ₹10L ଆୟ → ₹1.5–2 Cr", "aadarsha cover: baarshika ayara 15–20× — ₹10L aya → ₹1.5–2 Cr", "aadarsh cover: 15–20× vaarshik aay — ₹10L aay → ₹1.5–2 Cr"),
            fix = listOf("Raise cover to 15–20× annual income; review existing policies before buying new.", "ବାର୍ଷିକ ଆୟର 15–20× ପର୍ଯ୍ୟନ୍ତ କଭର୍ ବଢ଼ାନ୍ତୁ; ନୂଆ କିଣିବା ପୂର୍ବରୁ ବିଦ୍ୟମାନ ପଲିସିଗୁଡ଼ିକର ସମୀକ୍ଷା କରନ୍ତୁ।", "baarshika ayara 15–20× paryanta cover barhaantu; nua kiniba purbaru bidyamaana policygurikara samiksha karantu.", "cover ko barhaakara 15–20× vaarshik aay tak le jaaen; naya khareedane se pahale maujooda policies kee sameeksha karen.")
        ),
        FhcQuestion(
            n = 2, reverse = false, allowNa = false,
            title = listOf("Health Insurance", "ସ୍ୱାସ୍ଥ୍ୟ ବୀମା", "swaasthya bima", "svaasthy beema"),
            q = listOf("Do you have health insurance for yourself and your family?", "ଆପଣଙ୍କ ନିଜ ପାଇଁ ଏବଂ ଆପଣଙ୍କ ପରିବାର ପାଇଁ ସ୍ୱାସ୍ଥ୍ୟ ବୀମା ଅଛି କି?", "aapananka nija paain eban aapananka paribaara paain swaasthya bima achhi ki?", "kya aapake paas apane aur apane parivaar ke lie svaasthy beema hai?"),
            bench = listOf("Ideal protection: 8–10× annual income", "ଆଦର୍ଶ ସୁରକ୍ଷା: ବାର୍ଷିକ ଆୟର 8–10×", "aadarsha suraksha: baarshika ayara 8–10×", "aadarsh suraksha: 8–10× vaarshik aay"),
            fix = listOf("Add a family floater at 8–10× income cover; confirm the cashless hospital network.", "ଆୟର 8–10× କଭର୍ ସହିତ ଏକ ଫ୍ୟାମିଲି ଫ୍ଲୋଟର୍ ଯୋଡ଼ନ୍ତୁ; କ୍ୟାସଲେସ୍ ହସ୍ପିଟାଲ୍ ନେଟୱର୍କ ନିଶ୍ଚିତ କରନ୍ତୁ।", "ayara 8–10× cover sahita eka family floater yorntu; cashless hospital netawrka nishchita karantu.", "8–10× aay cover par ek family floater joren; cashless hospital network kee pushti karen.")
        ),
        FhcQuestion(
            n = 3, reverse = false, allowNa = false,
            title = listOf("Emergency Fund", "ଜରୁରୀକାଳୀନ ପାଣ୍ଠି", "jarurikalina paanthi", "aapaatakaaleen fund"),
            q = listOf("Do you have 3–6 months of expenses saved separately as an emergency fund?", "ଆପଣ ଜରୁରୀକାଳୀନ ପାଣ୍ଠି ଭାବରେ ୩–୬ ମାସର ଖର୍ଚ୍ଚ ଅଲଗା ଭାବରେ ସଞ୍ଚୟ କରିଛନ୍ତି କି?", "aapana jarurikalina paanthi bhaabare 3–6 maasara kharchcha alaga bhaabare sanchaya karichhanti ki?", "kya aapane aapaatakaaleen fund ke roop men 3–6 maheene ke kharch alag se bachaae hain?"),
            bench = listOf("3–6 months of household expenses, held separately", "3–6 ମାସର ଘରୋଇ ଖର୍ଚ୍ଚ, ଅଲଗା ଭାବରେ ରଖାଯାଇଥିବା", "3–6 maasara gharoi kharchcha, alaga bhaabare rakhaayaaithiba", "3–6 maheene ke ghareloo kharch, alag se rakhe gae"),
            fix = listOf("Park 3–6 months of expenses in a separate liquid account, not the salary account.", "ଦରମା ଆକାଉଣ୍ଟରେ ନୁହେଁ, ବରଂ ଏକ ଅଲଗା ଲିକ୍ୱିଡ୍ ଆକାଉଣ୍ଟରେ 3–6 ମାସର ଖର୍ଚ୍ଚ ରଖନ୍ତୁ।", "darama accountre nuhen, baran eka alaga likwid accountre 3–6 maasara kharchcha rakhantu.", "3–6 maheene ke kharchon ko ek alag liquid account men rakhen, na ki salary account men.")
        ),
        FhcQuestion(
            n = 4, reverse = false, allowNa = false,
            title = listOf("Financial Knowledge", "ଆର୍ଥିକ ଜ୍ଞାନ", "aarthika jnaana", "vitteey jnaan"),
            q = listOf("Do you understand the key concepts of personal finance?", "ଆପଣ ବ୍ୟକ୍ତିଗତ ଅର୍ଥବ୍ୟବସ୍ଥାର ମୁଖ୍ୟ ଧାରଣାଗୁଡ଼ିକୁ ବୁଝନ୍ତି କି?", "aapana byaktigata arthabyabasthaara mukhya dhaaranaaguriku bujhanti ki?", "kya aap vyaktigat vitt kee pramukh avadhaaranaaon ko samajhate hain?"),
            bench = listOf("Inflation · risk · equity · asset allocation", "ମୁଦ୍ରାସ୍ଫୀତି · ବିପଦ · ଇକ୍ୱିଟି · ସମ୍ପତ୍ତି ଆବଣ୍ଟନ", "mudraasphiti · bipada · ikwiti · sampatti aabantana", "mudraaspheeti · jokhim · equity · asset allocation"),
            fix = listOf("Cover inflation, risk, equity and asset allocation before selecting any product.", "କୌଣସି ପ୍ରଡକ୍ଟ ବାଛିବା ପୂର୍ବରୁ ମୁଦ୍ରାସ୍ଫୀତି, ବିପଦ, ଇକ୍ୱିଟି ଏବଂ ଆସେଟ୍ ଆଲୋକେସନ୍ ବିଷୟରେ ବିଚାର କରନ୍ତୁ।", "kaunasi pradakta baachhiba purbaru mudraasphiti, bipada, ikwiti eban asset allocation bishayare bichaara karantu.", "koee bhee utpaad chunane se pahale mudraaspheeti, jokhim, equity aur asset allocation ko cover karen.")
        ),
        FhcQuestion(
            n = 5, reverse = false, allowNa = true,
            title = listOf("Children's Higher Education", "ପିଲାମାନଙ୍କର ଉଚ୍ଚଶିକ୍ଷା", "pilaamaanankara uchchashiksha", "bachchon kee uchch shiksha"),
            q = listOf("Have you planned and started building your child's education fund?", "ଆପଣ ନିଜ ପିଲାର ଶିକ୍ଷା ପାଣ୍ଠି ଗଠନ ପାଇଁ ଯୋଜନା କରି ଆରମ୍ଭ କରିଛନ୍ତି କି?", "aapana nija pilaara shiksha paanthi gathana paain yojana kari aarambha karichhanti ki?", "kya aapane apane bachche ke shiksha fund ko banaane kee yojana banaee hai aur shuruaat kee hai?"),
            bench = listOf("Dedicated fund with a target amount and year", "ଏକ ଲକ୍ଷ୍ୟ ପରିମାଣ ଏବଂ ବର୍ଷ ସହିତ ଉତ୍ସର୍ଗୀକୃତ ପାଣ୍ଠି", "eka lakshya parimana eban barsha sahita utsargikrita paanthi", "ek lakshit rashi aur varsh ke saath samarpit fund"),
            fix = listOf("Open a dedicated education fund with a target amount and a target year.", "ଏକ ଟାର୍ଗେଟ୍ ପରିମାଣ ଏବଂ ଟାର୍ଗେଟ୍ ବର୍ଷ ସହିତ ଏକ ସ୍ୱତନ୍ତ୍ର ଶିକ୍ଷା ପାଣ୍ଠି ଖୋଲନ୍ତୁ।", "eka target parimana eban target barsha sahita eka swtantra shiksha paanthi kholantu.", "ek lakshit rashi aur lakshit varsh ke saath ek samarpit shiksha fund kholen.")
        ),
        FhcQuestion(
            n = 6, reverse = false, allowNa = true,
            title = listOf("Daughter's Marriage", "ଝିଅର ବିବାହ", "jhiara bibaaha", "betee kee shaadee"),
            q = listOf("Have you planned and started saving for your daughter's marriage?", "ଆପଣ ନିଜ ଝିଅର ବିବାହ ପାଇଁ ସଞ୍ଚୟ କରିବାକୁ ଯୋଜନା କରି ଆରମ୍ଭ କରିଛନ୍ତି କି?", "aapana nija jhiara bibaaha paain sanchaya karibaaku yojana kari aarambha karichhanti ki?", "kya aapane apanee betee kee shaadee ke lie bachat karane kee yojana banaee hai aur shuruaat kee hai?"),
            bench = listOf("Dedicated fund, started and growing", "ଉତ୍ସର୍ଗୀକୃତ ପାଣ୍ଠି, ଆରମ୍ଭ କରାଯାଇଛି ଏବଂ ବୃଦ୍ଧି ପାଉଛି", "utsargikrita paanthi, aarambha karaayaaichhi eban briddhi paauchhi", "samarpit fund, shuroo kiya gaya aur barh raha hai"),
            fix = listOf("Start a dedicated marriage fund with a target amount and a target year.", "ଏକ ଟାର୍ଗେଟ୍ ପରିମାଣ ଏବଂ ଟାର୍ଗେଟ୍ ବର୍ଷ ସହିତ ଏକ ସ୍ୱତନ୍ତ୍ର ବିବାହ ପାଣ୍ଠି ଆରମ୍ଭ କରନ୍ତୁ।", "eka target parimana eban target barsha sahita eka swtantra bibaaha paanthi aarambha karantu.", "ek lakshit rashi aur lakshit varsh ke saath ek samarpit vivaah fund shuroo karen.")
        ),
        FhcQuestion(
            n = 7, reverse = false, allowNa = false,
            title = listOf("Retirement Planning", "ଅବସର ଯୋଜନା", "abasara yojana", "sevaanivritti kee yojana"),
            q = listOf("Have you started building your retirement corpus?", "ଆପଣ ନିଜର ଅବସରକାଳୀନ ପାଣ୍ଠି ଗଠନ ଆରମ୍ଭ କରିଛନ୍ତି କି?", "aapana nijara abasarakalina paanthi gathana aarambha karichhanti ki?", "kya aapane apana retirement corpus banaana shuroo kar diya hai?"),
            bench = listOf("Corpus building actively against a target", "ଏକ ଲକ୍ଷ୍ୟ ବିରୁଦ୍ଧରେ ସକ୍ରିୟ ଭାବରେ କର୍ପସ୍ ଗଠନ", "eka lakshya biruddhare sakriya bhaabare corpus gathana", "ek lakshy ke viruddh sakriy roop se corpus ka nirmana"),
            fix = listOf("Set a retirement corpus target and the monthly SIP needed to reach it.", "ଏକ ଅବସରକାଳୀନ କର୍ପସ୍ ଟାର୍ଗେଟ୍ ସ୍ଥିର କରନ୍ତୁ ଏବଂ ସେଠାରେ ପହଞ୍ଚିବା ପାଇଁ ଆବଶ୍ୟକ ମାସିକ SIP ନିର୍ଦ୍ଧାରଣ କରନ୍ତୁ।", "eka abasarakalina corpus target sthira karantu eban sethaare pahanchiba paain aabashyaka maasika SIP nirddhaarana karantu.", "ek retirement corpus lakshy nirdhaarit karen aur vahan tak pahunchane ke lie aavashyak maasik SIP tay karen.")
        ),
        FhcQuestion(
            n = 8, reverse = true, allowNa = false,
            title = listOf("Loan Health", "ଋଣ ସ୍ୱାସ୍ଥ୍ୟ", "rina swaasthya", "lon kee sehat"),
            q = listOf("Do you have loans that are NOT properly covered?", "ଆପଣଙ୍କ ପାଖରେ ଏପରି ଋଣ ଅଛି କି ଯାହା ସଠିକ୍ ଭାବରେ କଭର୍ ହୋଇନାହିଁ?", "aapananka paakhare epari rina achhi ki yaaha sathik bhaabare cover hoinaahin?", "kya aapake paas aise lon hain jo theek se cover naheen kie gae hain?"),
            bench = listOf("Reverse scored — an uncovered loan is the risk", "ଓଲଟା ସ୍କୋର୍ କରାଯାଇଛି — ଏକ ଅସୁରକ୍ଷିତ ଋଣ ହେଉଛି ବିପଦ", "olata score karaayaaichhi — eka asurakshita rina heuchhi bipada", "ulte score — ek asurakshit rin jokhim hai"),
            fix = listOf("Cover every loan with term insurance, or clear the highest-cost debt first.", "ପ୍ରତ୍ୟେକ ଋଣକୁ ଟର୍ମ ଇନ୍ସୁରାନ୍ସ ଦ୍ୱାରା କଭର୍ କରନ୍ତୁ, କିମ୍ବା ପ୍ରଥମେ ସର୍ବାଧିକ ଖର୍ଚ୍ଚବହୁଳ ଋଣ ପରିଶୋଧ କରନ୍ତୁ।", "pratyeka rinaku term insurance dwaara cover karantu, kimba prathame sarbaadhika kharchchabahula rina parishodha karantu.", "har rin ko term insurance se cover karen, ya sabase adhik laagat vaale rin ko pahale chukaaen.")
        ),
        FhcQuestion(
            n = 9, reverse = false, allowNa = false,
            title = listOf("Savings Habit", "ସଞ୍ଚୟ ଅଭ୍ୟାସ", "sanchaya abhyaasa", "bachat kee aadat"),
            q = listOf("Do you save 20–30% of your monthly income consistently?", "ଆପଣ ନିଜର ମାସିକ ଆୟର ୨୦–୩୦% କ୍ରମାଗତ ଭାବରେ ସଞ୍ଚୟ କରନ୍ତି କି?", "aapana nijara maasika ayara 20–30% kramaagata bhaabare sanchaya karanti ki?", "kya aap apanee maasik aay ka 20–30% lagaataar bachaate hain?"),
            bench = listOf("20–30% of monthly income, every month", "ମାସିକ ଆୟର 20–30%, ପ୍ରତି ମାସରେ", "maasika ayara 20–30%, prati maasare", "har maheene maasik aay ka 20–30%"),
            fix = listOf("Automate a 20–30% transfer on salary day, before spending starts.", "ଖର୍ଚ୍ଚ ଆରମ୍ଭ ହେବା ପୂର୍ବରୁ, ଦରମା ଦିନରେ 20–30% ଟ୍ରାନ୍ସଫର୍ ସ୍ୱୟଂଚାଳିତ କରନ୍ତୁ।", "kharchcha aarambha heba purbaru, darama dinare 20–30% transfer swyanchalita karantu.", "kharch shuroo hone se pahale, salary vaale din 20–30% transfer ko svachaalit karen.")
        ),
        FhcQuestion(
            n = 10, reverse = false, allowNa = false,
            title = listOf("Written Financial Goals", "ଲିଖିତ ଆର୍ଥିକ ଲକ୍ଷ୍ୟ", "likhita aarthika lakshya", "likhit vitteey lakshy"),
            q = listOf("Do you have a written 10-year financial goal sheet?", "ଆପଣଙ୍କ ପାଖରେ ଲିଖିତ ୧୦-ବର୍ଷିଆ ଆର୍ଥିକ ଲକ୍ଷ୍ୟ ସିଟ୍ ଅଛି କି?", "aapananka paakhare likhita 10-barshia aarthika lakshya sit achhi ki?", "kya aapake paas 10 saal ka likhit vitteey lakshy patr hai?"),
            bench = listOf("Written goals with timelines and targets", "ସମୟସୀମା ଏବଂ ଲକ୍ଷ୍ୟ ସହିତ ଲିଖିତ ଲକ୍ଷ୍ୟ", "samayasima eban lakshya sahita likhita lakshya", "samay-seema aur lakshyon ke saath likhit lakshy"),
            fix = listOf("Write a 10-year goal sheet with amounts, dates and an instrument for each goal.", "ପ୍ରତ୍ୟେକ ଲକ୍ଷ୍ୟ ପାଇଁ ପରିମାଣ, ତାରିଖ ଏବଂ ଉପକରଣ ସହିତ ଏକ 10-ବର୍ଷର ଲକ୍ଷ୍ୟ ତାଲିକା ଲେଖନ୍ତୁ।", "pratyeka lakshya paain parimana, taarikha eban upakarana sahita eka 10-barshara lakshya taalika lekhantu.", "pratyek lakshy ke lie rashi, taareekhon aur ek instrument ke saath ek 10-varsheey lakshy sheet likhen.")
        ),
    )

    fun points(question: FhcQuestion, answer: FhcAnswer): Int = when (answer) {
        FhcAnswer.NA -> 0
        FhcAnswer.YES -> if (question.reverse) 0 else 5
        FhcAnswer.PARTIAL -> 3
        FhcAnswer.NO -> if (question.reverse) 5 else 0
    }

    data class Result(
        val earned: Int,
        val available: Int,
        val answered: Int,
        val percent: Int,
        val scaled: Double,
        val zone: FhcZone,
        val priorities: List<Int>
    )

    fun score(answers: Map<Int, FhcAnswer>): Result {
        val answered = questions.filter { answers[it.n] != null && answers[it.n] != FhcAnswer.NA }
        val earned = answered.sumOf { points(it, answers[it.n]!!) }
        val available = answered.size * 5
        val percent = if (available == 0) 0 else Math.round(earned * 100.0 / available).toInt()
        val scaled = if (available == 0) 0.0 else earned * 50.0 / available
        val zone = when {
            percent >= 72 -> FhcZone.GREEN
            percent >= 42 -> FhcZone.AMBER
            else -> FhcZone.RED
        }
        val priorities = answered
            .filter { points(it, answers[it.n]!!) < 5 }
            .sortedWith(compareBy({ points(it, answers[it.n]!!) }, { it.n }))
            .take(3)
            .map { it.n }
        return Result(earned, available, answered.size, percent, scaled, zone, priorities)
    }

    fun zoneLabel(zone: FhcZone, lang: Lang): String = when (zone) {
        FhcZone.GREEN -> S.get("fhc.excellent", lang)
        FhcZone.AMBER -> S.get("fhc.good", lang)
        FhcZone.RED -> S.get("fhc.attention", lang)
    }
}