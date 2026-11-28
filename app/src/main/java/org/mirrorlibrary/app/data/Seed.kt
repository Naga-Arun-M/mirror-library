package org.mirrorlibrary.app.data

enum class BookRole(val label: String) {
    CORE("Core"),
    COMPANION("Companion"),
    OPTIONAL("Optional"),
    SET_ASIDE("Set aside"),
    UNREVIEWED("Not yet reviewed"),
}

private class B(val title: String, val author: String, val role: BookRole, val why: String)
private class Sub(val title: String, val books: List<B>)
private class Sec(
    val id: String, val numeral: String, val title: String, val kanji: String, val reading: String,
    val tagline: String, val asks: String, val terms: List<Pair<String, String>>, val faces: String,
    val subs: List<Sub>,
)

private val C = BookRole.CORE
private val P = BookRole.COMPANION
private val O = BookRole.OPTIONAL
private val X = BookRole.SET_ASIDE
private val U = BookRole.UNREVIEWED

private val library = listOf(
    Sec(
        "mind", "I", "Mind and Consciousness", "心", "kokoro",
        "The oldest question, asked in the modern voice: why is there an inner life at all?",
        "Starts from experience itself. Psychology and philosophy of mind ask what the mind is and why there is anything it is like to be a subject. Jung widens the question to the Self that includes and exceeds the ego.",
        listOf(
            "The hard problem" to "Why experience exists at all, beyond function.",
            "The Self (Jung)" to "The centre and totality of the psyche, larger than the ego.",
            "Individuation" to "The lifelong process of becoming whole.",
            "Mass-mindedness" to "Jung's warning in The Undiscovered Self: the individual dissolves into the crowd.",
        ),
        "Physics (does observation matter?), Vedanta (the witness), Gnostic (the spark in the human).",
        listOf(
            Sub("Depth psychology", listOf(
                B("The Undiscovered Self", "C. G. Jung, 1957", C, "Short, serious, and the right doorway: the individual versus the mass."),
                B("From Unconsciousness to Consciousness", "EPUB, author not confirmed", C, "A keeper; read for its movement from reaction to awareness."),
            )),
            Sub("Philosophy of mind", listOf(
                B("The Conscious Mind", "David Chalmers", O, "The hard problem argued in full. Dense; take it when philosophy of mind pulls you."),
            )),
            Sub("Applied neuroscience and practice", listOf(
                B("Becoming Supernatural", "Joe Dispenza", C, "A practice manual for attention and state. Treat the physiology as his interpretation."),
            )),
        ),
    ),
    Sec(
        "physics", "II", "Physics and Reality", "星", "hoshi",
        "Where the study of matter reaches the edge of the observer.",
        "Asks what the physical world is and what the act of knowing it does. Quantum theory made the observer a hard question; a few writers take that as an opening toward consciousness and wholeness.",
        listOf(
            "Complementarity" to "Wave and particle as complementary descriptions.",
            "Implicate order" to "Bohm: an enfolded whole from which the manifest unfolds.",
            "Monistic idealism" to "Goswami: consciousness is the ground of being.",
            "Holographic model" to "Each part reflecting the whole, as Talbot presents it.",
        ),
        "Mind (the observer), Vedanta (the one ground), Hermetic (as above, so below).",
        listOf(
            Sub("Quantum physics", listOf(
                B("Physics and Philosophy", "Werner Heisenberg", C, "The anchor. Read first so the bolder books have something solid under them."),
            )),
            Sub("Metaphysics and philosophy of physics", listOf(
                B("The Self-Aware Universe", "Amit Goswami", P, "The bold idealist case for consciousness as primary. Interpretive, not mainstream consensus."),
            )),
            Sub("Holographic and implicate-order models", listOf(
                B("The Holographic Universe", "Michael Talbot", P, "A wide, readable tour of Bohm and Pribram; speculative by design."),
            )),
        ),
    ),
    Sec(
        "imagination", "III", "Imagination", "波", "nami",
        "A single teaching, told many ways: consciousness is the creator, and imagination is how it moves.",
        "Neville Goddard offers one idea with many faces: imagination is God at work in the person, and to assume the feeling of the wish fulfilled is to plant it. Less a philosophy to compare than a method to try.",
        listOf(
            "The assumption" to "Living from the feeling of the wish already fulfilled.",
            "I AM" to "Consciousness as the one creative principle.",
            "State" to "A condition of consciousness one occupies.",
            "Revision" to "Rewriting a remembered scene in imagination.",
        ),
        "Vedanta (I AM), Hermetic (mentalism), Scripture (the Bible read inwardly).",
        listOf(
            Sub("Neville Goddard", listOf(
                B("Feeling Is the Secret", "Neville Goddard", C, "The shortest statement of the method."),
                B("The Power of Awareness", "Neville Goddard", C, "The widest view of consciousness as the cause."),
                B("The Law and the Promise", "Neville Goddard", C, "The method joined to scripture."),
                B("Resurrection", "Neville Goddard", C, "The inner reading of the central Christian story."),
                B("Six further titles", "Neville Goddard", X, "Same teaching restated: Awakened Imagination, At Your Command, Creative Use of Imagination, He Breaks the Shell, Out of This World, Prayer: The Art of Believing."),
            )),
        ),
    ),
    Sec(
        "vedanta", "IV", "Non-dual and Vedanta", "山", "yama",
        "The Self is not a thing among things. It is the seeing in all seeing.",
        "Advaita Vedanta and Sankhya ask what remains when every object, thought and sense is set aside. The witness is already here; ignorance is the only veil. Read the Mandukya first and slowly; the rest of this room is its commentary.",
        listOf(
            "Turiya" to "The fourth: the witness of waking, dream and deep sleep.",
            "Atman / Brahman" to "The Self and the Absolute, found to be one.",
            "Maya" to "The appearance that veils the one as many.",
            "Purusha / Prakriti" to "Sankhya's witness and its field.",
            "Gunas" to "Sattva, rajas, tamas: the three strands of nature.",
            "Viveka" to "Discrimination between seer and seen.",
        ),
        "Mind (the witness), Imagination (I AM), Yoga (Sankhya is its philosophy), Gnostic (the spark).",
        listOf(
            Sub("Upanishads (Mandukya)", listOf(
                B("Mandukya Upanishad", "Swami Nikhilananda", C, "The main edition. Twelve verses with Gaudapada's karika."),
                B("Mandukya Upanishad", "Swami Krishnananda", P, "Commentary to read beside Nikhilananda."),
                B("Mandukya Upanishad", "Madabushi edition", X, "Duplicate of the above."),
            )),
            Sub("Advaita (Ashtavakra, Nisargadatta)", listOf(
                B("I Am That", "Nisargadatta Maharaj", C, "Keep the PDF with searchable text; the other is a duplicate."),
                B("Ashtavakra Gita", "Swami Chinmayananda", C, "The sharpest non-dual text. Byrom's translation is the same text, not a separate book."),
            )),
            Sub("Sankhya", listOf(
                B("The Samkhya Philosophy", "N. Sinha", C, "The main Sankhya text."),
                B("Sankhya Philosophy", "Banerji", O, "A second view, when the first is clear."),
                B("Shyaam Priya handout", "primer", P, "A quick orientation to the 25 tattvas."),
            )),
        ),
    ),
    Sec(
        "yoga", "V", "Yoga, Tantra and Practice", "蓮", "hasu",
        "Not what is true, but how to stay in it.",
        "The question turns from knowing to doing: how is the restless mind quieted, and how is attention turned into a doorway? Practice outruns reading here. A page of the Sutras held for a week is worth more than the whole book skimmed.",
        listOf(
            "Chitta vritti nirodha" to "Yoga Sutras 1.2: the stilling of the mind's movements.",
            "Ashtanga" to "The eight limbs of yoga.",
            "Dharana" to "Concentration; fixing attention.",
            "Samadhi" to "Absorption; the seer abiding in itself.",
        ),
        "Vedanta (Sankhya is its root), Mind (attention), Hermetic (inner alchemy).",
        listOf(
            Sub("Classical yoga", listOf(
                B("Yoga Sutras of Patanjali", "Sri Swami Satchidananda", C, "The classical method with a clear, practical commentary."),
            )),
            Sub("Tantra", listOf(
                B("The Book of Secrets", "Osho", C, "Tantra's 112 methods. Take selections, not one sitting."),
                B("Vigyan Bhairav Tantra, Vol. 1", "Osho", X, "Overlaps The Book of Secrets."),
            )),
            Sub("Lived accounts", listOf(
                B("Autobiography of a Yogi", "Paramahansa Yogananda, 1946", C, "The practice as a lived story."),
                B("Aghora", "Robert E. Svoboda", P, "The Aghori path through a disciple's account."),
            )),
        ),
    ),
    Sec(
        "hermetic", "VI", "Hermetic and Alchemy", "月", "tsuki",
        "As above, so below: the cosmos and the mind are one pattern.",
        "How do the many reflect the One, and how can the human rise through the spheres to the divine? From late-antique Egypt and Greece into Renaissance and modern occult thought. The Kybalion is a 1908 synthesis, not an ancient text; let Mead's Corpus Hermeticum show what the older current said.",
        listOf(
            "Nous" to "Divine mind; the intellect that knows God.",
            "Correspondence" to "As above, so below.",
            "The Great Work" to "Alchemy as transformation of the practitioner.",
            "Mentalism" to "The All is Mind; the universe is mental.",
        ),
        "Kabbalah (the same ladder), Gnostic (descent and return), Imagination (mentalism).",
        listOf(
            Sub("Hermetica", listOf(
                B("The Kybalion", "Three Initiates, 1908 (EPUB)", C, "A good compass if read as a 1908 synthesis."),
                B("Corpus Hermeticum", "G. R. S. Mead (EPUB)", C, "The ancient core. Poimandres first."),
                B("Hermetica", "Mead (PDF)", O, "Wider collection; useful for the fragments."),
                B("The Emerald Tablet of Hermes", "EPUB", C, "Short. Read it often, not once."),
            )),
            Sub("Alchemy", listOf(
                B("Alchemy and Mysticism", "Alexander Roob", P, "A rich visual atlas of alchemical imagery."),
            )),
            Sub("Hall's encyclopaedic works", listOf(
                B("The Secret Teachings of All Ages", "Manly P. Hall", P, "A grand reference; use it by chapter."),
                B("Man: The Grand Symbol of the Mysteries", "Manly P. Hall", P, "Hall's focused study of the human as microcosm."),
                B("Spiritual Centers in Man", "Manly P. Hall", U, "Placement still undecided."),
            )),
        ),
    ),
    Sec(
        "kabbalah", "VII", "Kabbalah", "樹", "ki",
        "The Tree of Life: creation as a pattern of ten emanations and twenty-two letters.",
        "How does the infinite become the finite, and how can a person climb back? The answer is a structure: the sefirot, the paths between them, and the Hebrew letters as the building material of the world. Sefer Yetzirah is brief and cryptic; two translations side by side clarify each other.",
        listOf(
            "Sefirot" to "The ten emanations of the Tree.",
            "32 paths" to "Ten sefirot and twenty-two letters.",
            "Three mothers" to "Alef, Mem, Shin: air, water, fire.",
            "Ein Sof" to "The limitless, beyond the Tree.",
        ),
        "Hermetic (the same ladder), Gnostic (emanation), Scripture (the Hebrew source).",
        listOf(
            Sub("Sefer Yetzirah", listOf(
                B("Sefer Yetzirah", "Thompson / Marson, with Saadia", C, "A modern edition with the classical commentary."),
                B("Sepher Yetzirah", "W. W. Westcott", C, "The Golden Dawn-era translation; keep beside the first."),
            )),
            Sub("Western Qabalah", listOf(
                B("The Mystical Qabalah", "Dion Fortune", C, "The Western door into the Tree."),
            )),
            Sub("History", listOf(
                B("Jewish Mysticism", "J. Abelson", U, "Added to the shelf, not yet read; role provisional."),
            )),
        ),
    ),
    Sec(
        "gnostic", "VIII", "Gnostic", "光", "hikari",
        "A spark of the divine is held in matter, and knowledge is how it remembers itself.",
        "Why is the world as it is, and who is the one who feels a stranger in it? The answer is a drama: the pleroma, the fall of Sophia, the Demiurge, the archons, and a divine spark awakened by gnosis. Start with Hoeller for the map, then the Nag Hammadi texts: Thomas, John, Truth, Philip, Thunder.",
        listOf(
            "Gnosis" to "Knowledge by acquaintance; awakening, not belief.",
            "Pleroma" to "The fullness from which the aeons emanate.",
            "Demiurge" to "The lesser maker of the material world.",
            "Archons" to "The rulers who bind the soul to fate.",
            "Sophia" to "Wisdom, whose fall begins the drama.",
        ),
        "Vedanta (the spark and the witness), Hermetic (descent and return), Scripture (the Gospels read inwardly).",
        listOf(
            Sub("Modern introduction", listOf(
                B("Hoeller (introduction)", "Stephan A. Hoeller", C, "The best first book for this area."),
            )),
            Sub("Primary texts", listOf(
                B("The Nag Hammadi Library", "ed. James M. Robinson", C, "The primary texts. Not yet located; find it."),
                B("Pistis Sophia", "G. R. S. Mead (EPUB)", P, "The Coptic revelation in Mead's translation."),
            )),
            Sub("Anthologies and history", listOf(
                B("The Gnostic Bible", "ed. Barnstone & Meyer", O, "Reference anthology; dip in rather than read through."),
                B("Pagan Regeneration", "H. R. Willoughby", U, "On the shelf, not yet read. Provisional."),
            )),
        ),
    ),
    Sec(
        "scripture", "IX", "Scripture and Apocrypha", "砂", "suna",
        "The older record: the stories beneath the later systems.",
        "The texts the other rooms keep quoting: a canon, a set of books left outside it, and the visionary Enochic tradition that fed Jewish and Christian imagination.",
        listOf(
            "Apocrypha" to "Books outside the Protestant canon, within the KJV.",
            "Watchers" to "The angels who descend in Enoch.",
            "Apocalypse" to "An unveiling; a revelation of hidden things.",
        ),
        "Gnostic (reinterpreting the same stories), Kabbalah (the Hebrew source), Imagination (the Bible as inner drama).",
        listOf(
            Sub("Canon with Apocrypha", listOf(
                B("King James Bible with Apocrypha", "EPUB", C, "The root text of the English tradition."),
            )),
            Sub("Enochic literature", listOf(
                B("The Book of Enoch", "R. H. Charles (EPUB)", C, "The scholarly edition."),
                B("The Complete Book of Enoch", "Jay Winter (PDF)", X, "A second, non-scholarly rendering."),
            )),
        ),
    ),
    Sec(
        "outer", "X", "The Outer Shelf", "竹", "take",
        "Ritual, society and symbol: the practical and organisational edge of the tradition.",
        "Ceremonial magic, Theosophy, Freemasonry and grand systems: historically important and often colourful. Read them to see how the tradition organised itself, not as the foundation of the rooms before. All are on the shelf, not yet read.",
        listOf(
            "Ceremonial magic" to "Ritual practice from the grimoire tradition.",
            "Theosophy" to "The nineteenth-century synthesis of East and West.",
            "Freemasonry" to "Initiatory symbolism in lodge form.",
        ),
        "Hermetic (ritual afterlife of its symbols), Kabbalah (Western Qabalah), Gnostic (Theosophy's reception).",
        listOf(
            Sub("Ceremonial magic", listOf(
                B("The Lesser Key of Solomon", "ed. S. L. M. Mathers", U, "The classic grimoire compilation."),
                B("Applied Magic", "Dion Fortune", U, "Essays on magical practice."),
            )),
            Sub("Theosophy", listOf(
                B("Fundamentals of the Esoteric Philosophy", "G. de Purucker", U, "A Theosophical systematic."),
                B("Occult Science in India", "L. Jacolliot", U, "Period colour, not scholarship."),
            )),
            Sub("Freemasonry", listOf(
                B("Traces of a Hidden Tradition", "Isabel Cooper-Oakley", U, "On the hidden stream of Masonry and secret societies."),
                B("The Hidden Life in Freemasonry", "C. W. Leadbeater", U, "A Theosophical reading of Masonic ritual."),
                B("Symbolical Masonry", "H. L. Haywood", U, "A study of Masonic symbolism."),
            )),
            Sub("Grand systems", listOf(
                B("A New Model of the Universe", "P. D. Ouspensky", U, "An early twentieth-century attempt at a grand system."),
            )),
        ),
    ),
)

suspend fun LibraryDao.seedIfEmpty() {
    if (sectionTotal() > 0) return
    library.forEachIndexed { si, s ->
        insertSection(
            SectionEntity(
                s.id, s.numeral, s.title, s.kanji, s.reading, s.tagline, s.asks,
                s.terms.joinToString("\n") { "${it.first}|${it.second}" }, s.faces, si,
            )
        )
        s.subs.forEachIndexed { ui, sub ->
            val subId = insertSubsection(SubsectionEntity(sectionId = s.id, title = sub.title, sortOrder = ui))
            sub.books.forEachIndexed { bi, b ->
                insertBook(BookEntity(subsectionId = subId, title = b.title, author = b.author, role = b.role.name, why = b.why, sortOrder = bi))
            }
        }
    }
}
