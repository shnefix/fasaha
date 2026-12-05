package app.fasaha.data

/**
 * The script preloaded on first start: the history of AI as a narrated story, written from the
 * facts in Mnemo's `ai_history_source.md`, in the format of `ai_history_prompt.md`.
 */
object SeedScript {
    const val TITLE = "The Long Road to Thinking Machines"
    const val TOPIC = "History of tech"

    /** The same story in the catalog (`stories/long-road-to-thinking-machines.txt`). */
    const val CATALOG_ID = "long-road-to-thinking-machines"

    val TEXT =
        """
The Long Road to Thinking Machines
A narrated history of artificial intelligence, 1943 to 2024

[NARRATOR: low, unhurried. Soft synth under the opening.]

CHAPTER 1: THE DREAM

In the shadow of the Second World War, a quiet revolution began not with steel or fire, but with a question: could a machine ever think?

In 1943, Warren McCulloch and Walter Pitts introduced the first mathematical model of an artificial neuron. It was a simple mechanism: weighted inputs, a threshold, and an output that was either on or off. Yet every artificial neural network that followed, down to the vast systems of today, descends from that modest sketch.

Seven years later, Alan Turing sidestepped the slippery question of whether machines can think. In its place he proposed a game. If you cannot tell a machine's answers from a person's, he argued, then you have no principled reason to deny that it is intelligent. The imitation game, later called the Turing test, became the field's most enduring yardstick.

Then came the summer of 1956. At Dartmouth College, John McCarthy, Marvin Minsky, Nathaniel Rochester and Claude Shannon gathered a small band of researchers around an audacious proposal, and with it the name "artificial intelligence" was coined. That gathering marks the official birth of AI as an academic discipline. Optimism was boundless.

The same year, Allen Newell, Herbert Simon and Cliff Shaw unveiled the Logic Theorist, a program that proved theorems from Principia Mathematica. It treated reasoning as a search through possible steps, and it is often called the first AI program. By 1959, Arthur Samuel's checkers player was improving by playing against itself, and his paper made a new phrase fashionable: machine learning.

[MUSIC SWELLS]

CHAPTER 2: HYPE AND THE FIRST WINTER

In 1958, Frank Rosenblatt built the perceptron, a single-layer network that learned to sort simple pictures from examples. The press was intoxicated. Newspapers promised machines that would soon walk, talk and even be conscious of their own existence.

The decade that followed was full of dazzling demonstrations. In 1966, Joseph Weizenbaum's ELIZA played a therapist by matching patterns and turning your words back into questions. It understood nothing, yet people confided in it anyway, a phenomenon now called the ELIZA effect. At SRI, a wobbling robot named Shakey became the first machine to plan its own actions, and along the way it gave us the A-star search algorithm.

Yet as the 1960s unfolded, the cracks began to show. In 1969, Marvin Minsky and Seymour Papert published Perceptrons, a rigorous book proving that a single-layer perceptron could not learn even a function as simple as exclusive or. The verdict was devastating. Funding for neural networks dried up for more than a decade.

In 1973, the Lighthill Report told the British government that AI had failed to deliver on its grandiose promises. Budgets were slashed on both sides of the Atlantic. The field entered its first winter: a long, cold season of scepticism in which the word "intelligence" became almost an embarrassment.

CHAPTER 3: RULES AND BOOM

The thaw came from an unexpected direction. Instead of building minds, researchers began bottling expertise. Expert systems captured the knowledge of specialists as long chains of if-then rules. In 1980, Digital Equipment Corporation put one called XCON to work configuring computer orders, and it saved the company millions of dollars a year. AI had found its first genuine commercial triumph.

Governments took notice. In 1982, Japan launched its ambitious Fifth Generation Computer project, a ten-year plan to build reasoning machines. It ultimately fell short, but it jolted Britain and the United States into funding AI again.

Meanwhile, the neural network idea was being quietly resurrected. That same year, John Hopfield showed that a network could store memories as stable states of an energy landscape, and physicists began to take the subject seriously. Then, in 1986, David Rumelhart, Geoffrey Hinton and Ronald Williams popularised backpropagation: a way to train networks with hidden layers by sending the error backwards, layer by layer. The puzzle that had crippled the perceptron was finally solved.

But booms breed overreach. Expert systems proved brittle and ruinously expensive to maintain, and in 1987 the market for specialised LISP machines collapsed almost overnight. A second winter descended, and it lingered into the early 1990s.

CHAPTER 4: QUIET BUILDERS

While the headlines moved on, a handful of researchers kept working in the cold. In 1989, Yann LeCun's convolutional network learned to read handwritten ZIP codes on American mail; later versions would read a large share of the cheques written in the United States.

In 1992, Gerald Tesauro's TD-Gammon taught itself backgammon by playing millions of games against itself, and it reached nearly the level of the world's best players. In 1995, Corinna Cortes and Vladimir Vapnik refined the support vector machine, an elegant method that draws the widest possible margin between categories. For years it eclipsed neural networks on benchmark after benchmark.

In 1997, two very different milestones arrived. Sepp Hochreiter and Jürgen Schmidhuber gave recurrent networks a memory with gates, the LSTM, so that information could survive across long sequences. And in New York, IBM's Deep Blue defeated the world chess champion Garry Kasparov. Its victory came from brute-force search and painstakingly tuned rules, not from learning, but the symbolism was unmistakable.

In 2006, Hinton and his colleagues showed how to train deep networks one layer at a time, and a new name took hold: deep learning. Three years later, Fei-Fei Li's team released ImageNet, more than fourteen million labelled images. Nobody yet knew it, but the stage was set.

CHAPTER 5: THE DEEP LEARNING EXPLOSION

In 2011, IBM's Watson beat two champions at the television quiz Jeopardy!, a public spectacle that put AI back on the evening news. But the true earthquake came a year later, in an academic competition.

In 2012, Alex Krizhevsky, Ilya Sutskever and Geoffrey Hinton entered a convolutional network called AlexNet in the ImageNet challenge. Trained on two graphics cards, it cut the error rate so sharply that the runner-up looked obsolete overnight. Almost every vision lab in the world changed course within months.

Breakthroughs now arrived in rapid succession. In 2013, word2vec turned words into points in space, where meaning became geometry: king minus man plus woman landed near queen. Networks learned to play Atari games from raw pixels, to invent convincing faces, and to grow hundreds of layers deep.

In 2016, DeepMind's AlphaGo defeated Lee Sedol at Go, a game long considered too intuitive for machines. One of its moves was so unorthodox that commentators assumed it was a mistake, until it won the game. And in 2017, a modest paper titled "Attention Is All You Need" introduced the Transformer, the architecture on which nearly everything that followed would be built.

CHAPTER 6: THE AGE OF LANGUAGE MODELS

From 2018, language models trained on vast amounts of text began to show an uncanny fluency. BERT read sentences in both directions at once; GPT learned simply by predicting the next word. In 2020, GPT-3 showed that sheer scale could unlock abilities nobody had explicitly taught it.

The same year, AlphaFold 2 predicted the shapes of proteins with astonishing accuracy, resolving a riddle that had confounded biologists for fifty years. Soon, systems that turned a sentence into a painting made the public gasp.

Then, in November 2022, ChatGPT arrived, and within two months it had reached a hundred million users. Machines that could converse, explain and draft were suddenly part of ordinary life. GPT-4 and a wave of open models followed, and the debate about risk and regulation moved from seminar rooms to parliaments.

In 2024, the circle closed in a remarkable way. The Nobel Prize in Physics went to John Hopfield and Geoffrey Hinton for the foundations of neural networks, and the prize in Chemistry honoured the creators of AlphaFold. That same year, the European Union passed its AI Act, the first comprehensive law for artificial intelligence.

CONCLUSION

Look back along the road and a pattern emerges: a bold promise, a feverish boom, a bitter winter, and then, from the people who refused to give up, a breakthrough that nobody quite predicted.

Perhaps that is the real lesson. Progress in this field has never been a straight line. It has been a tide that rushes in and draws back, and each time it returns, it reaches a little further up the shore.

The long road to thinking machines has always been built by those who keep working through the winter.
        """.trimIndent()
}
