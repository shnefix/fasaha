package app.fasaha.data

/** Built-in stories, part 3: the history of technology. Each has three chapters. */
internal object Stories3 {
    val all: List<BuiltInScript> by lazy {
        listOf(
            BuiltInScript("The Enchantress of Numbers", "History of tech", LOVELACE),
            BuiltInScript("The Machine That Broke the Code", "History of tech", ENIGMA),
            BuiltInScript("The Tiny Switch That Changed Everything", "History of tech", TRANSISTOR),
            BuiltInScript("The Web That Was Given Away", "History of tech", WEB),
            BuiltInScript("The Phone That Fit in a Pocket", "History of tech", PHONE),
            BuiltInScript("The Bug in the Machine", "History of tech", HOPPER),
        )
    }

    private val LOVELACE =
        """
The Enchantress of Numbers
Ada Lovelace and the first vision of the computer

[NARRATOR: elegant and admiring. A Victorian drawing room, a ticking clock.]

CHAPTER 1: A POET'S DAUGHTER

Ada Lovelace was born in 1815, the only legitimate child of the poet Lord Byron. Her mother, determined that Ada should not inherit her father's volatile temperament, had her tutored rigorously in mathematics and science.

The result was a rare combination. Ada possessed a disciplined, analytical mind, yet she never lost her father's imagination. She later described her own approach as "poetical science".

CHAPTER 2: THE ANALYTICAL ENGINE

At the age of seventeen, Ada met the mathematician Charles Babbage, who showed her a working fragment of his calculating machine. She was captivated. Babbage went on to design something far more ambitious: the Analytical Engine, a general-purpose mechanical computer that could, in principle, be programmed with punched cards.

In 1843, Ada translated an article about the engine from French into English. Her own notes, added to the translation, turned out to be three times longer than the original. Among them was a detailed method for calculating a sequence of numbers known as Bernoulli numbers, often described as the first published computer program.

CHAPTER 3: BEYOND NUMBERS

What makes Ada's notes truly remarkable is not the program but the vision. She suggested that the engine might manipulate not only numbers but any symbols, and that it might one day compose elaborate pieces of music. In other words, she glimpsed the idea of a universal computer more than a century before one was built.

The Analytical Engine was never completed, and Ada died in 1852, at only thirty-six. Today, a programming language bears her name, and the second Tuesday of October is celebrated as Ada Lovelace Day, honouring women in science and technology.
        """.trimIndent()

    private val ENIGMA =
        """
The Machine That Broke the Code
The secret war of the codebreakers at Bletchley Park

[NARRATOR: tense and hushed. The clatter of machinery behind closed doors.]

CHAPTER 1: AN UNBREAKABLE CIPHER

During the Second World War, the German armed forces relied on a cipher machine called Enigma. It looked rather like a typewriter, but inside, a set of rotating wheels scrambled every letter in a different way, each time a key was pressed. The settings changed every day, and the number of possible combinations was astronomical.

German commanders were confident that the code could never be broken.

CHAPTER 2: A HEAD START FROM POLAND

In fact, the first breakthrough came before the war even began. In the early 1930s, a brilliant Polish mathematician, Marian Rejewski, working with his colleagues Jerzy Różycki and Henryk Zygalski, had worked out how the machine was wired. In 1939, weeks before the invasion of Poland, they shared their findings with British and French intelligence.

At Bletchley Park, a country house north of London, the British built on this work. Alan Turing and Gordon Welchman designed an electromechanical device called the Bombe, which could rapidly test possible settings and eliminate the wrong ones.

CHAPTER 3: SECRETS KEPT FOR DECADES

By the height of the war, thousands of people, the majority of them women, worked at Bletchley Park, decoding messages around the clock. Later, to attack an even more complex German cipher, the engineer Tommy Flowers built Colossus, one of the world's first programmable electronic computers.

Historians generally agree that the codebreakers' work shortened the war, perhaps by a considerable time, and saved many lives. Yet everyone involved was sworn to secrecy, and their story remained hidden until the 1970s.

The legacy of Bletchley Park reaches far beyond the war. It helped give birth to the computer age, and it showed what can be achieved when talented people from very different backgrounds work together on a single, urgent problem.
        """.trimIndent()

    private val TRANSISTOR =
        """
The Tiny Switch That Changed Everything
From the transistor to the microchip

[NARRATOR: energetic and clear. A soft electronic pulse.]

CHAPTER 1: THE TROUBLE WITH VACUUM TUBES

The earliest electronic computers were enormous. ENIAC, completed in 1945, filled a large room and used around eighteen thousand vacuum tubes, glass bulbs that acted as electronic switches. The tubes were fragile, consumed vast amounts of power, and burned out with frustrating regularity.

If computers were ever to become smaller and more reliable, they needed a better switch.

CHAPTER 2: A BREAKTHROUGH AT BELL LABS

In December 1947, at Bell Laboratories in New Jersey, John Bardeen and Walter Brattain, working in a group led by William Shockley, demonstrated the first working transistor. It was a small, rather awkward-looking device, made from a crystal of germanium, but it could amplify and switch electrical signals without a glowing tube.

The three men shared the Nobel Prize in Physics in 1956. Transistors soon appeared in hearing aids and portable radios, and gradually replaced vacuum tubes in computers.

CHAPTER 3: A WHOLE CIRCUIT ON A CHIP

The next leap came in 1958 and 1959, when Jack Kilby at Texas Instruments and Robert Noyce at Fairchild Semiconductor independently found ways to build many transistors, and the connections between them, on a single piece of material. This was the integrated circuit, or microchip.

In 1965, Gordon Moore observed that the number of components on a chip was doubling at a steady pace, a trend later known as Moore's law. For decades, it held remarkably well. Today, a single chip in a smartphone can contain many billions of transistors, each far smaller than a virus.

Almost every device we use, from cars to coffee machines, depends on these tiny switches, quietly turning on and off billions of times every second.
        """.trimIndent()

    private val WEB =
        """
The Web That Was Given Away
How a proposal at a physics laboratory connected the world

[NARRATOR: friendly and optimistic. The faint hum of an office.]

CHAPTER 1: A PROBLEM OF INFORMATION

In the late 1980s, CERN, the European physics laboratory near Geneva, was home to thousands of scientists from around the world. They used many different computers, and sharing information between them was a constant headache.

A British software engineer named Tim Berners-Lee had an idea. In March 1989, he wrote a proposal for a system that would link documents together using hypertext, so that a reader could jump from one page to another with a single click. His supervisor famously scribbled on the cover: "Vague but exciting".

CHAPTER 2: THE FIRST WEBSITE

By the end of 1990, Berners-Lee had built the essential pieces: a language for writing pages, known as HTML; a set of rules for transferring them, called HTTP; a system of addresses, now called URLs; and the first web browser and web server. The world's first website explained what the web was and how to use it.

It is important to distinguish the web from the internet. The internet, a global network of computers, already existed. The web was a new way of using it, an easy, visual layer of linked pages built on top.

CHAPTER 3: A GIFT TO THE WORLD

The most consequential decision came in April 1993, when CERN made the web's software available to everyone, free of charge and without royalties. Anyone, anywhere, could build a website or a browser without asking permission.

The effect was explosive. Within a few years, millions of people were online, and the web transformed commerce, education, politics and daily life.

Berners-Lee could have become immensely wealthy. Instead, he chose openness. Today he continues to campaign for a web that is free, open and respectful of its users, a reminder that some of the most valuable inventions are those that are shared.
        """.trimIndent()

    private val PHONE =
        """
The Phone That Fit in a Pocket
From a brick-sized handset to a computer in every hand

[NARRATOR: upbeat and conversational. The ring of an old telephone.]

CHAPTER 1: THE FIRST CALL

On the third of April 1973, on a street in New York, an engineer from Motorola named Martin Cooper made the first public call from a handheld mobile phone. Rather mischievously, he called a rival engineer at Bell Labs, which was racing to build its own device.

The phone weighed more than a kilogram and was roughly the size of a brick. Its battery lasted for about thirty minutes of conversation and took around ten hours to recharge.

CHAPTER 2: FROM LUXURY TO NECESSITY

It took another decade for the first commercial handheld phone to reach the market, in 1983. It was extraordinarily expensive, and for years mobile phones remained a symbol of wealth and status.

Gradually, however, they became smaller, cheaper and far more capable. The arrival of digital networks in the 1990s brought clearer calls and a new, unexpected favourite: the text message. The first one was sent in December 1992. It simply said "Merry Christmas".

CHAPTER 3: A COMPUTER IN EVERY HAND

In 2007, Apple introduced the iPhone, with a large touchscreen and a full web browser. It was not the first smartphone, but it changed what people expected a phone to be. Android phones followed, and app stores opened the door to millions of programs.

Today, billions of people carry a smartphone, far more powerful than the computers that guided the first astronauts to the Moon. It has become our camera, map, bank and library, and for many people around the world, it is their only connection to the internet.

The journey from Cooper's brick to the slim device in your pocket took only a few decades, yet it has reshaped the way humanity lives, works and communicates.
        """.trimIndent()

    private val HOPPER =
        """
The Bug in the Machine
Grace Hopper and the art of talking to computers

[NARRATOR: lively and witty. The whirr of an old computer.]

CHAPTER 1: A MOTH IN THE RELAY

In September 1947, engineers working on the Harvard Mark II computer found the cause of a malfunction: a moth trapped in one of the machine's relays. They taped it into the logbook with a wry note describing it as the "first actual case of bug being found".

The word "bug" had in fact been used for technical faults since at least the days of Thomas Edison. But the story became a favourite of Grace Hopper, a mathematician and naval officer who worked on the team, and she told it often.

CHAPTER 2: TEACHING COMPUTERS ENGLISH

In the early days, programming meant writing long strings of numbers or cryptic codes that only specialists could understand. Hopper believed that this was unnecessary. Computers, she argued, should be made to understand something closer to human language.

Many colleagues insisted it was impossible. Undeterred, she developed one of the first compilers, a program that translates human-readable instructions into the machine's own code. Her work strongly influenced COBOL, a programming language designed for business, which used words such as "add" and "move". Remarkably, programs written in COBOL are still running in banks and governments today.

CHAPTER 3: A LEGENDARY CAREER

Hopper served in the United States Navy for decades and retired as a rear admiral, one of the oldest serving officers of her time. She was a gifted teacher, famous for handing out pieces of wire about thirty centimetres long to show audiences how far light travels in a nanosecond.

She also loved to challenge conventional thinking. One of her favourite sayings was that it is easier to ask forgiveness than permission.

Every time someone writes code in a readable language, they are, in a small way, following the path that Grace Hopper cleared.
        """.trimIndent()
}
