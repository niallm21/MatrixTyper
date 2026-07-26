package com.niallm.cubesolver;

/**
 * The "Learn to solve" course: the classic beginner layer-by-layer method,
 * taught bottom-up (white cross first, yellow layer last) with the cube held
 * yellow-centre up, green-centre front - the way most modern tutorials teach.
 *
 * Step kinds:
 *   INFO  - text + explorable cube state
 *   DEMO  - the algorithm animates on the model with narration
 *   TRY   - user taps the moves (algorithm shown)
 *   QUIZ  - user taps the moves from memory (hint available)
 *   DRILL - stopwatch drill on the user's physical cube
 *
 * When {@code setup} is null and an algorithm is present, the start state is
 * the inverse of the algorithm applied to a solved cube - so every demo and
 * practice run ends on a fully solved cube, which learners find satisfying
 * and which also self-checks the content.
 */
public final class LessonData {

    public static final int INFO = 0, DEMO = 1, TRY = 2, QUIZ = 3, DRILL = 4;

    public static final class Step {
        public final int kind;
        public final String title;
        public final String text;
        public final String alg;    // may be null
        public final String setup;  // explicit setup moves; null = inverse of alg
        public final int reps;      // DRILL only

        Step(int kind, String title, String text, String alg, String setup, int reps) {
            this.kind = kind;
            this.title = title;
            this.text = text;
            this.alg = alg;
            this.setup = setup;
            this.reps = reps;
        }
    }

    public static final class Lesson {
        public final String title;
        public final String subtitle;
        public final Step[] steps;

        Lesson(String title, String subtitle, Step[] steps) {
            this.title = title;
            this.subtitle = subtitle;
            this.steps = steps;
        }
    }

    static Step info(String t, String text) { return new Step(INFO, t, text, null, null, 0); }
    static Step info(String t, String text, String setup) { return new Step(INFO, t, text, null, setup, 0); }
    static Step demo(String t, String text, String alg) { return new Step(DEMO, t, text, alg, null, 0); }
    static Step tryit(String t, String text, String alg) { return new Step(TRY, t, text, alg, null, 0); }
    static Step quiz(String t, String text, String alg) { return new Step(QUIZ, t, text, alg, null, 0); }
    static Step drill(String t, String text, String alg, int reps) { return new Step(DRILL, t, text, alg, null, reps); }

    /** Colour scheme for learn mode: yellow up, green front (white down). */
    public static final int[] LEARN_CLASSES = {
            Palette.YELLOW, Palette.ORANGE, Palette.GREEN,
            Palette.WHITE, Palette.RED, Palette.BLUE,
    };

    public static final Lesson[] LESSONS = {

        new Lesson("The cube & the moves", "Notation, and your first algorithm", new Step[]{
            info("Meet your cube",
                "A cube has 6 fixed CENTRES (they never move - the centre colour IS that face's "
                + "colour), 12 EDGES (2 stickers) and 8 CORNERS (3 stickers). Solving means putting "
                + "edges and corners in place around the centres.\n\nHold your cube like the model: "
                + "YELLOW centre on top, GREEN centre facing you. Drag the model to look around it."),
            demo("The six faces",
                "Every move is a quarter turn of one face, named by position: Up, Right, Front, "
                + "Down, Left, Back. A letter on its own means CLOCKWISE, as if you were looking "
                + "straight at that face. Press play and watch each one.",
                "U R F D L B"),
            demo("Primes and doubles",
                "R' (\"R prime\") is R turned COUNTER-clockwise - the exact undo of R. U2 means "
                + "turn the top twice (a half turn). That's the whole language of cubing!",
                "R R' U2"),
            tryit("Your first algorithm",
                "This 4-move pattern is nicknamed the \"sexy move\" and shows up everywhere in "
                + "cubing. Tap the move buttons in order - the model follows your taps.",
                "R U R' U'"),
            quiz("From memory",
                "Now the same four moves from memory (there's a hint button if you blank). Notice "
                + "your fingers starting to remember instead of your head - that's exactly how "
                + "cubers get fast.",
                "R U R' U'"),
            drill("Muscle memory",
                "Grab your REAL cube (solved is easiest to watch). Do R U R' U' six times in a row "
                + "- the cube comes back exactly to where it started. If it didn't, you slipped! "
                + "Use Start and tap Rep after each round. Smooth first, fast later.",
                "R U R' U'", 6),
        }),

        new Lesson("The white cross", "Daisy first, then drop the petals", new Step[]{
            info("Goal: the daisy",
                "First real stage: get the 4 white EDGES around the white centre so their side "
                + "colours match the side centres - the \"white cross\".\n\nThe easy route is the "
                + "DAISY: first bring the 4 white edge stickers up around the YELLOW centre, like "
                + "petals. No algorithm - just turn faces to float each white edge sticker to the "
                + "top. Petal order doesn't matter."),
            demo("Drop a petal",
                "When a petal's OTHER colour matches the centre below it (here the green petal sits "
                + "above the green centre), turn that face twice - F2 - and the edge drops down "
                + "next to the white centre, perfectly placed.",
                "F2"),
            demo("Line up, then drop",
                "Usually a petal isn't over its matching centre yet. Turn the TOP until it is, then "
                + "drop it. Here: U' lines the green petal up with the green centre, F2 drops it. "
                + "Repeat for all four petals and the white cross is done.",
                "U' F2"),
            info("Practice on your cube",
                "Scramble your real cube and try it: build the daisy, then line up and drop each "
                + "petal. When you finish, look at the bottom: a white cross, and each side colour "
                + "matching its centre. This stage is meant to be figured out by looking - take "
                + "your time, speed comes free with practice."),
        }),

        new Lesson("White corners", "One trigger fills the whole first layer", new Step[]{
            info("Find and position a corner",
                "Now fill in the 4 white corners to finish the white layer. Find a corner with a "
                + "white sticker in the TOP layer. Using only U turns, park it directly ABOVE its "
                + "home - the slot between the two side centres matching its other two colours. "
                + "Keep white on the bottom the whole time."),
            demo("The trigger",
                "With the corner parked above the front-right slot, the sexy move R U R' U' drops "
                + "it in. Watch how the corner dives into place.",
                "R U R' U'"),
            demo("Stubborn corners",
                "If the white sticker faces sideways or the corner lands twisted, don't force "
                + "anything - just repeat the trigger. It may take 3 or even 5 rounds, but it "
                + "always clicks in, and it can never break your cross.",
                "R U R' U' R U R' U' R U R' U'"),
            quiz("Trigger from memory",
                "One round of the trigger, from memory.",
                "R U R' U'"),
            drill("Trigger drill",
                "On your real cube: six triggers in a row bring the cube back to where it started. "
                + "Drill until it flows without thinking - this movement is half of everything "
                + "you'll ever do on a cube.",
                "R U R' U'", 6),
            info("Finish the layer",
                "Insert all four corners on your cube. The bottom layer should now be solid white "
                + "with a matching colour \"T\" on every side.\n\nCorner already sitting in the "
                + "bottom but wrong? Hold it at front-right and do one trigger - it pops out into "
                + "the top layer, then insert it properly."),
        }),

        new Lesson("The middle layer", "Two mirror algorithms", new Step[]{
            info("Spot a middle edge",
                "Goal: the 4 middle-layer edges. Look in the TOP layer for an edge with NO yellow "
                + "sticker. Turn U until its front sticker makes a solid vertical line with a side "
                + "centre. Now look at its TOP sticker: does it match the centre on the RIGHT or "
                + "the LEFT? That decides which algorithm to use."),
            demo("Send it right",
                "Top sticker matches the RIGHT centre: U R U' R'  U' F' U F. It's friendlier than "
                + "it looks - a sexy move with R, then a reversed one with F.",
                "U R U' R' U' F' U F"),
            demo("Send it left",
                "Top sticker matches the LEFT centre: the mirror image, U' L' U L  U F U' F'.",
                "U' L' U L U F U' F'"),
            quiz("Right insert, from memory",
                "Tap out the right-hand insert from memory. (Hint button's there if you need it.)",
                "U R U' R' U' F' U F"),
            info("Wrong or flipped edge?",
                "If an edge is already in the middle layer but in the wrong slot or flipped: do the "
                + "right-insert to push ANY top edge into that slot - the wrong one pops up to the "
                + "top, and you can insert it properly. Four edges placed = two layers done!"),
        }),

        new Lesson("The yellow cross", "One algorithm, up to three rounds", new Step[]{
            demo("Dot, L, line, cross",
                "Flip your attention to the top. Ignore side colours - just get a yellow CROSS "
                + "shape. One algorithm does it all: F R U R' U' F' (F, sexy move, F').",
                "F R U R' U' F'"),
            info("How to hold it",
                "Look at the yellow pattern on top before each round:\n\n• DOT (no yellow edges "
                + "up): do the algorithm from any angle.\n• L-SHAPE: turn the top so the two "
                + "yellow arms point LEFT and BACK, then do it.\n• LINE: hold the line horizontal "
                + "(left-right), then do it.\n\nEach round upgrades you: dot → L → line → CROSS. "
                + "Three rounds at most."),
            quiz("Cross algorithm, from memory",
                "F, sexy move, F' - tap it out from memory.",
                "F R U R' U' F'"),
        }),

        new Lesson("Yellow edges", "Match the cross to the centres", new Step[]{
            demo("The edge switcher",
                "Now make the cross edges' SIDE colours match their centres. Turn U and count how "
                + "many you can line up at once - usually two. This algorithm switches the other "
                + "two: R U R' U R U2 R'.",
                "R U R' U R U2 R'"),
            info("How to hold it",
                "• Two ADJACENT edges correct: turn U so the correct pair sit at the BACK and "
                + "RIGHT, run the algorithm, then align the top with U.\n• Two OPPOSITE edges "
                + "correct: run it once from any angle - you'll get the adjacent case, then solve "
                + "that.\n\nAfter this, the whole cross matches the side centres."),
            quiz("Switcher from memory",
                "R U R' U R U2 R' - remember: for U2, tap U twice.",
                "R U R' U R U2 R'"),
        }),

        new Lesson("Place the last corners", "Right position first, twist later", new Step[]{
            demo("The corner cycler",
                "Get each remaining corner into its correct POSITION - twisted is fine for now. A "
                + "corner is \"positioned\" when its three sticker colours match the three faces "
                + "it touches, in any order. This algorithm cycles the other three corners while "
                + "one stays put: U R U' L' U R' U' L.",
                "U R U' L' U R' U' L"),
            info("How to hold it",
                "Find a corner that's already in its right position. Hold it at FRONT-RIGHT and "
                + "run the algorithm - repeat until all four corners are positioned (once or "
                + "twice usually).\n\nNo corner positioned at all? Run it once from any angle and "
                + "look again - one will be."),
            quiz("Cycler from memory",
                "U R U' L' U R' U' L - the only algorithm in the method that uses both hands' "
                + "index triggers. Tap it out.",
                "U R U' L' U R' U' L"),
        }),

        new Lesson("The final twist", "Finish line - and don't panic", new Step[]{
            demo("Twist a corner",
                "Last stage! Hold the cube so an unsolved corner is at FRONT-RIGHT on top, and "
                + "repeat R' D' R D until that corner's yellow sticker faces UP (takes 2 or 4 "
                + "rounds). WARNING: the rest of the cube will look scrambled while you do this - "
                + "that is normal and it repairs itself when the last corner is done.",
                "R' D' R D R' D' R D"),
            info("Corner to corner",
                "When a corner is done, DON'T rotate the whole cube: turn ONLY the top (U) to "
                + "bring the next unsolved corner to the front-right, and repeat R' D' R D again. "
                + "After the last corner, give the top a final turn to line everything up - and "
                + "the cube is SOLVED."),
            drill("Corner trigger drill",
                "Drill R' D' R D on your real cube - six rounds return it to where it started. "
                + "This is the move you'll finish every solve with.",
                "R' D' R D", 6),
            info("You can now solve any cube!",
                "The whole method, in order:\n\n1. Daisy → white cross\n2. White corners (trigger)"
                + "\n3. Middle edges (right/left insert)\n4. Yellow cross (F sexy F')\n5. Yellow "
                + "edges (switcher)\n6. Position corners (cycler)\n7. Twist corners (R' D' R D)"
                + "\n\nScramble your cube and go - keep these lessons open as a cheat sheet. "
                + "First solves take a few minutes; that's normal. And if you ever get lost, the "
                + "Scan screen will rescue your cube."),
        }),
    };

    private LessonData() {}
}
