package learner.experiment;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.algorithm.lstar.mealy.ExtensibleLStarMealy;
import de.learnlib.filter.statistic.Counter;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.oracle.MembershipOracle;
import de.learnlib.oracle.membership.SULOracle;
import de.learnlib.query.DefaultQuery;
import learner.monitoredsul.MonitoredSUL;
import learner.util.Util;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.common.util.Pair;
import net.automatalib.exception.FormatException;
import net.automatalib.exception.ModelCheckingException;
import net.automatalib.modelchecker.ltsmin.monitor.LTSminMonitorIOBuilder;
import net.automatalib.modelchecking.ModelChecker;
import net.automatalib.word.Word;
import net.automatalib.word.WordBuilder;

public class ControlledBBCExperiment {

    /**
     * name to give to the resulting .dot-file and .pdf-file
     * - extensions are added automatically
     * - the number of the hypothesis gets added automatically
     */
    public static String FINAL_MODEL_FILENAME = "results/learnedModel",
            INTERMEDIATE_HYPOTHESIS_FILENAME = "results/hypothesis",
            ERROR_HYPOTHESIS_FILENAME = "results/hyp.before.crash.dot",
            CONFIRMED_CEX_FILENAME = "results/counterexamples.txt";


    // for every iteration
    /**
     * For controlled experiments only: store every hypotheses as a file. Useful for
     * 'debugging' if the learner does not terminate (hint: the TTT-algorithm
     * produces many hypotheses).
     */
    public  boolean saveAllHypotheses = true;


    private final Map<String, String> propertyLTLStrings;
    private final LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner;
    private final ModelChecker<String, MealyMachine<?, String, ?, String>, String, MealyMachine<?, String, ?, String>> modelChecker;
    private final MembershipOracle<String, Word<String>> membershipOracle;
    private final EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle;
    private final Consumer<Pair<String, DefaultQuery<String, Word<String>>>> propertyViolationCallback;
    private final MonitoredSUL<String,String> monitoredSUL;
    private final Alphabet<String> alphabet;

    /**
     * More detailed experiment.example of running a black-box checking experiment. Also
     * prints some statistics about the experiment
     *
     * @param propertyLTLStrings Mapping from property labels to LTL strings
     * @param learner        learner Learning algorithm, wrapping the SUL
     * @param equivalenceOracle       Testing algorithm, wrapping the SUL
     * @param propertyViolationCallback Callback for disproven properties
     * @param monitoredSUL       A SUL monitored for non-determinism which keeps counters for the
     *                       number of symbols and for the number of resets that have been sent to
     *                       the SUL (for statistics)
     * @param inputAlphabet       Input alphabet
     * @throws Exception
     */
    public ControlledBBCExperiment(Map<String, String> propertyLTLStrings,
                                LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner,
                                EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle,
                                Consumer<Pair<String, DefaultQuery<String, Word<String>>>> propertyViolationCallback,
                                MonitoredSUL<String,String> monitoredSUL, Alphabet<String> inputAlphabet) {

        this.propertyLTLStrings=propertyLTLStrings;
        this.learner=learner;
        this.modelChecker=new LTSminMonitorIOBuilder<String, String>()
            .withString2Input(Function.identity())
            .withString2Output(Function.identity())
            .create();
        this.membershipOracle=new SULOracle<>(monitoredSUL);
        this.equivalenceOracle=equivalenceOracle;
        this.propertyViolationCallback=propertyViolationCallback;
        this.monitoredSUL=monitoredSUL;
        this.alphabet=inputAlphabet;

        // create results dir, and if it already exists make it empty
        File results_dir=new File("results");
        results_dir.mkdirs();
        File[] contents = results_dir.listFiles();
        if (contents != null) {
            for (File file : contents) {
                file.delete();
            }
        }
    }

    public void printRivestShapireInfo() {
        System.out.println("-----------------");
        System.out.println("access sequences");
        System.out.println("-----------------");
        ExtensibleLStarMealy<String, String> x = (ExtensibleLStarMealy<String, String>) learner;
        for ( Word<String> accesseq : x.getObservationTable().getShortPrefixes() ) {
            System.out.println(accesseq);
        }
        System.out.println("-----------------");
        System.out.println("suffixes");
        System.out.println("-----------------");
        // ExtensibleLStarMealy<String, String> x = (ExtensibleLStarMealy<String, String>) learner;
        for ( Word<String> accesseq : x.getObservationTable().getSuffixes() ) {
            System.out.println(accesseq);
        }
        System.out.println("-----------------");
    }

    public  void run()  {
        try {
            // prepare some counters for printing statistics
            int stage = 0;
            long lastNrResetsValue = 0, lastNrSymbolsValue = 0;


            Counter nrSymbols = monitoredSUL.getNrSymbols();
            Counter nrResets = monitoredSUL.getNrResets();

            // learn the first hypothesis
            System.out.println("start learning");
            learner.startLearning();

            Map<String, DefaultQuery<String, Word<String>>> violatedProperties = new HashMap<>();
            long testingResets=0,testingSymbols=0,learningResets=0,learningSymbols=0;
            while (true) {
                //// uncomment next line to print observation table when learning with Rivest Shapire
                //printRivestShapireInfo();

                // store hypothesis as file
                if (saveAllHypotheses) {
                    String outputFilename = INTERMEDIATE_HYPOTHESIS_FILENAME + stage;
                    Util.produceOutput(outputFilename, learner.getHypothesisModel(), alphabet, false);
                    System.out.println("model size " + learner.getHypothesisModel().getStates().size());
                }

                // Print statistics
                System.out.println(stage + ": " + Calendar.getInstance().getTime());
                // Log number of queries/symbols
                System.out.println("Hypothesis size: " + learner.getHypothesisModel().size() + " states");
                long roundResets = nrResets.getCount() - lastNrResetsValue,
                        roundSymbols = nrSymbols.getCount() - lastNrSymbolsValue;
                learningResets=learningResets+roundResets;
                learningSymbols=learningSymbols+roundSymbols;
                lastNrResetsValue = nrResets.getCount();
                lastNrSymbolsValue = nrSymbols.getCount();
                System.out.println("round learning queries/symbols: " + roundResets + "/" + roundSymbols);
                System.out.println("  total learning queries/symbols: " + learningResets + "/" + learningSymbols);
                System.out.println("    total learning+testing queries/symbols: " + lastNrResetsValue + "/" + lastNrSymbolsValue);

                // perform model checking for the properties that haven't been disproven
                DefaultQuery<String, Word<String>> refinement_cex = null;
                for (Map.Entry<String, String> prop: propertyLTLStrings.entrySet()) {
                    String propLabel = prop.getKey();
                    if (violatedProperties.containsKey(propLabel)) {
                        continue;
                    }

                    String propLtlString = prop.getValue();

                    System.out.println("Model checking for property " + propLabel);
                    DefaultQuery<String, Word<String>> mc_cex = getModelCheckerCounterexample(modelChecker, learner.getHypothesisModel(), alphabet, propLtlString);
                    // process the model checking counterexample, if there is one
                    if (mc_cex != null) {
                        Word<String> ins = mc_cex.getInput();
                        Word<String> hypOuts = mc_cex.getOutput();
                        Word<String> sulOuts = membershipOracle.answerQuery(ins);

                        if (hypOuts.equals(sulOuts)) {
                            // the SUL violates the property as well, since it has the same outputs for
                            // the model checking counterexample as the hypothesis
                            violatedProperties.put(propLabel, mc_cex);

                            System.out.println("SUL violates property " + propLabel + ". Counterexample: " + mc_cex);
                            this.propertyViolationCallback.accept(Pair.of(propLabel, mc_cex));

                            try (PrintWriter writer = new PrintWriter(new BufferedWriter(new FileWriter(CONFIRMED_CEX_FILENAME, true)))) {
                                String currentUTCDateTime = ZonedDateTime.now( ZoneOffset.UTC ).format( DateTimeFormatter.ISO_INSTANT );
                                writer.println();
                                writer.println("Timestamp          : " + currentUTCDateTime);
                                writer.println("Property           : " + propLabel);
                                writer.println("Hypothesis         : " + stage);
                                writer.println("SUT Counterexample");
                                writer.println("  Counterexample   : " + mc_cex);
                                writer.println("    Hyp. outputs   : " + hypOuts);
                                writer.println("    SUL outputs    : " + sulOuts);
                            }
                        } else if (refinement_cex == null) {
                            // the SUL and hypothesis have distinct outputs for the model checking
                            // counterexample. This counterexample is therefore invalid for the SUL
                            // but it can be used to refine the hypothesis
                            refinement_cex = new DefaultQuery<>(Word.epsilon(), ins, sulOuts);
                            System.out.println("Spurious model checking counterexample for " + propLabel + ": " + refinement_cex);
                        }
                    }
                }

                // perform equivalence checking if and only if there is no spurious model checking
                // counterexample, since such a counterexample can already be used for hypothesis
                // refinement
                if (refinement_cex == null) {
                    System.out.println("Checking for equivalence");
                    DefaultQuery<String, Word<String>> eq_cex = equivalenceOracle.findCounterExample(learner.getHypothesisModel(), alphabet);

                    refinement_cex = eq_cex;
                }

                // Log number of queries/symbols
                roundResets = nrResets.getCount() - lastNrResetsValue;
                roundSymbols = nrSymbols.getCount() - lastNrSymbolsValue;
                testingResets=testingResets+roundResets;
                testingSymbols=testingSymbols+roundSymbols;
                lastNrResetsValue = nrResets.getCount();
                lastNrSymbolsValue = nrSymbols.getCount();
                System.out.println("round testing queries/symbols: " + roundResets + "/" + roundSymbols);
                System.out.println("  total testing queries/symbols: " + testingResets + "/" + testingSymbols);
                System.out.println("    total learning+testing queries/symbols: " + lastNrResetsValue + "/" + lastNrSymbolsValue);


                if (refinement_cex == null) {
                    // No counterexample found, stop checking
                    System.out.println("\nFinished black-box checking!");
                    if (!violatedProperties.isEmpty()) {
                        System.out.println("Confirmed that the SUL violates (at least) the following properties:");
                        for (Map.Entry<String, DefaultQuery<String, Word<String>>> propCex: violatedProperties.entrySet()) {
                            String label = propCex.getKey();
                            DefaultQuery<String, Word<String>> cex = propCex.getValue();

                            System.out.println("  - " + label);
                            System.out.println("    Counterexample: " + cex);
                        }
                    }
                    if (violatedProperties.size() < propertyLTLStrings.size()) {
                        System.out.println("The SUL may or may not violate these properties:");
                        for (Map.Entry<String, String> prop: propertyLTLStrings.entrySet()) {
                            String propLabel = prop.getKey();

                            if (!violatedProperties.containsKey(propLabel)) {
                                System.out.println("  - " + propLabel);
                            }
                        }
                    }
                    Util.produceOutput(FINAL_MODEL_FILENAME, learner.getHypothesisModel(), alphabet, true);
                    break;
                } else {
                    // Counterexample found, rinse and repeat
                    System.out.println();
                    stage++;
                    learner.refineHypothesis(refinement_cex);
                }
            }
        } catch (Exception e) {
            try {
                Util.produceOutput(ERROR_HYPOTHESIS_FILENAME, learner.getHypothesisModel(), alphabet, true);
            } catch (Exception ne) {
                e.addSuppressed(ne);
            }
            throw new IllegalStateException("Black-box checking experiment failed", e);
        }
    }

    // use the model checker and convert its counterexample Mealy machine into a DefaultQuery
    public static DefaultQuery<String, Word<String>> getModelCheckerCounterexample(ModelChecker<String, MealyMachine<?, String, ?, String>, String, MealyMachine<?, String, ?, String>> modelChecker, MealyMachine<?, String, ?, String> model, Alphabet<String> inputAlphabet, String property) throws ModelCheckingException, FormatException {
        MealyMachine cex_mealy = null;
        try {
            cex_mealy = modelChecker.findCounterExample(model, inputAlphabet, property);
        } catch (ModelCheckingException e) {
            if (e.getCause() != null) {
                if (e.getCause() instanceof FormatException) {
                    throw (FormatException) e.getCause();
                }
            }
            throw e;
        }

        if (cex_mealy == null) {
            return null;
        }

        WordBuilder<String> inputBuilder = new WordBuilder<>();
        WordBuilder<String> outputBuilder = new WordBuilder<>();

        Object state = cex_mealy.getInitialState();
        while (state != null) {
            Object nextTrans = null;
            String nextInput = null;

            for (String input: inputAlphabet) {
                Object trans = cex_mealy.getTransition(state, input);
                if (trans != null) {
                    assert nextTrans == null; // assert that the current state has exactly one transition
                    nextTrans = trans;
                    nextInput = input;
                }
            }

            if (nextTrans == null) {
                break;
            }

            String nextOutput = (String) cex_mealy.getTransitionOutput(nextTrans);

            inputBuilder.append(nextInput);
            outputBuilder.append(nextOutput);

            state = cex_mealy.getSuccessor(nextTrans);
        }

        return new DefaultQuery<>(Word.epsilon(), inputBuilder.toWord(), outputBuilder.toWord());
    }
}
