package com.swamendu.incrm

/**
 * Quotes shown on the splash. Deliberately unattributed: writing a line in a
 * famous person's mouth is how fake quotes spread, so these are either common
 * sayings or written for this app.
 */
data class Quote(val text: String, val category: String)

object Quotes {

    val all: List<Quote> = listOf(
        // Confidence
        Quote("You are not asking for a favour. You are offering a solution.", "Confidence"),
        Quote("The person in front of you has a problem. You have read about it.", "Confidence"),
        Quote("Speak slower than you think you should. It reads as certainty.", "Confidence"),
        Quote("You do not need to be liked in the first minute. You need to be clear.", "Confidence"),
        Quote("Know your numbers and you will never be lost for words.", "Confidence"),
        Quote("A calm voice closes more files than a clever one.", "Confidence"),
        Quote("You have survived every difficult call so far.", "Confidence"),
        Quote("Preparation is the only confidence that does not fade.", "Confidence"),
        Quote("Ask the question you are afraid to ask. That is where the sale lives.", "Confidence"),
        Quote("Nobody remembers the awkward pause. They remember whether you helped.", "Confidence"),
        Quote("Dress like the meeting matters, because it does.", "Confidence"),
        Quote("You are the expert in the room. Act like the one who read the fine print.", "Confidence"),
        Quote("Two things win trust: knowing your product, and admitting what you do not know.", "Confidence"),
        Quote("Say the price out loud in practice, until it sounds ordinary.", "Confidence"),
        Quote("Confidence is not volume. It is consistency.", "Confidence"),
        Quote("Start with the smallest true sentence. The rest follows.", "Confidence"),

        // Self recognition
        Quote("You are not your last rejection. You are your average over a year.", "Self"),
        Quote("Count the calls you made, not the ones you feared.", "Self"),
        Quote("Every advisor you admire had a month they do not talk about.", "Self"),
        Quote("Your worth is not a monthly number, but your habits are.", "Self"),
        Quote("Do the boring follow-up. That is where character is built.", "Self"),
        Quote("You cannot control the answer. You control the preparation.", "Self"),
        Quote("Being new is a stage, not an identity.", "Self"),
        Quote("Rest is part of the work, not a reward for it.", "Self"),
        Quote("Learn one thing from every 'no'. That is a paid education.", "Self"),
        Quote("Compare yourself to last year, not to the person beside you.", "Self"),
        Quote("You are allowed to be tired and still be good at this.", "Self"),
        Quote("Write down what worked. Memory flatters and forgets.", "Self"),
        Quote("The habit of showing up beats the habit of waiting for motivation.", "Self"),
        Quote("Your reputation is built in the follow-ups nobody sees.", "Self"),
        Quote("You will be wrong some days. Be useful on the others.", "Self"),
        Quote("Slow progress is still progress. Stopping is the only real failure.", "Self"),
        Quote("Ask for help earlier than feels comfortable.", "Self"),

        // Money
        Quote("Money is not a moral test. It is a tool for choices.", "Money"),
        Quote("Protect the downside first. Growth is easier when you cannot be wiped out.", "Money"),
        Quote("An emergency fund is not savings. It is insurance you own yourself.", "Money"),
        Quote("Premium is not an expense. It is the price of a promise kept.", "Money"),
        Quote("Do not sell a product. Sell the version of their future that survives a bad year.", "Money"),
        Quote("Compounding rewards patience more than cleverness.", "Money"),
        Quote("The cheapest cover you will ever buy is the one you bought young.", "Money"),
        Quote("Budget for the year, not the mood.", "Money"),
        Quote("Debt with no cover is a risk you are handing to your family.", "Money"),
        Quote("Wealth is quiet. Show-offs are usually leveraged.", "Money"),
        Quote("Small monthly amounts beat large intentions.", "Money"),
        Quote("Write the goal with a number and a date, or it is a wish.", "Money"),
        Quote("Inflation is the silent premium you pay for doing nothing.", "Money"),
        Quote("Buy protection before you buy returns.", "Money"),
        Quote("A written plan survives a bad month. A mental plan does not.", "Money"),
        Quote("Your client's money is their life in numbers. Treat it that way.", "Money"),
        Quote("Saving is a habit. Investing is a discipline. Both are learned.", "Money"),

        // Age
        Quote("Age is a number. Preparation is a decision.", "Age"),
        Quote("Starting at forty beats wishing at sixty.", "Age"),
        Quote("The best time to buy cover was ten years ago. The second best is today.", "Age"),
        Quote("Retirement is not an age, it is a number in an account.", "Age"),
        Quote("You are never too young for a premium you can afford, or too old for a plan you can start.", "Age"),
        Quote("Every decade changes the price. That is not pressure, it is arithmetic.", "Age"),
        Quote("A thirty-year-old who starts beats a forty-year-old who plans.", "Age"),
        Quote("Youth buys time. Time buys the corpus.", "Age"),
        Quote("Age does not decide your value to a client. Attention does.", "Age"),
        Quote("Late is a feeling. Late is rarely a fact.", "Age"),

        // No
        Quote("A no is a direction, not a verdict.", "The next no"),
        Quote("Every no narrows the field. That is progress.", "The next no"),
        Quote("Ask why not. You will learn more than from a yes.", "The next no"),
        Quote("No today is often a yes with a later date.", "The next no"),
        Quote("You are not rejected. A proposal was.", "The next no"),
        Quote("The one who hears no most often learns fastest.", "The next no"),
        Quote("Log the no with the reason. It becomes your best training material.", "The next no"),
        Quote("A clear no is kinder than a slow maybe. Be grateful for clarity.", "The next no"),
        Quote("Move on before the no becomes an argument.", "The next no"),
        Quote("Ten no's and one yes is a business, not a failure.", "The next no"),
        Quote("Do not chase a no you already understood.", "The next no"),
        Quote("Ask again in six months. Circumstances move faster than people admit.", "The next no"),
        Quote("The fear of no costs more than the no itself.", "The next no"),

        // Client
        Quote("The client is not always right, but they are always the one paying.", "Client"),
        Quote("Correct the fact, protect the relationship.", "Client"),
        Quote("Listen twice as long as you speak. The gap is where the need hides.", "Client"),
        Quote("A client who argues is still engaged. Worry when they go quiet.", "Client"),
        Quote("Never sell something you would not explain to their family.", "Client"),
        Quote("Say what it does not cover. That sentence sells the rest.", "Client"),
        Quote("Their urgency is not your emergency. Stay steady.", "Client"),
        Quote("Write down what they told you. Then read it back.", "Client"),
        Quote("A client who feels heard will forgive a higher price.", "Client"),
        Quote("Follow up once more than feels polite.", "Client"),
        Quote("You are advising a household, not a form.", "Client"),
        Quote("The best referral is a claim you handled well.", "Client"),
        Quote("Answer the phone. Half the market is won by answering.", "Client"),
        Quote("Remember the name, the number and the last thing they said.", "Client"),
        Quote("Do not defend a product. Solve a problem.", "Client"),
        Quote("If it is wrong for them, say so. You will be remembered for it.", "Client"),
        Quote("Price is a question until value is clear.", "Client"),
        Quote("A promise made in a good month must survive a bad one.", "Client"),

        // Discipline
        Quote("Plan tomorrow tonight. Morning decisions are expensive.", "Discipline"),
        Quote("Twenty calls beat two hours of rearranging your list.", "Discipline"),
        Quote("The first call of the day sets the tone. Make it an easy one.", "Discipline"),
        Quote("Close the app after each call and write the note. Future you will thank you.", "Discipline"),
        Quote("Do the hardest call before lunch.", "Discipline"),
        Quote("Keep the pipeline full and the pressure drops.", "Discipline"),
        Quote("One extra follow-up a day is 250 a year.", "Discipline"),
        Quote("Track the work, not the mood.", "Discipline"),
        Quote("Small promises to yourself, kept, build the big ones.", "Discipline"),
        Quote("Finish the day by writing tomorrow's first three calls.", "Discipline"),
        Quote("A tidy list is a calm mind.", "Discipline"),
        Quote("Do not open a new file until the last one has a next step.", "Discipline")
    )

    /** Rotates on every launch, lock-out and unlock. */
    fun next(ctx: android.content.Context): Quote {
        if (all.isEmpty()) return Quote("Let's begin.", "Welcome")
        val index = Prefs.nextQuoteIndex(ctx, all.size)
        return all[index]
    }
}
