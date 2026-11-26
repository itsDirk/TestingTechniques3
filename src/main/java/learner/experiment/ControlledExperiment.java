package learner.experiment;

import de.learnlib.algorithm.lstar.mealy.ExtensibleLStarMealy;
import learner.util.Util;
import learner.monitoredsul.MonitoredSUL;
import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.filter.statistic.Counter;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.query.DefaultQuery;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

import java.io.File;
import java.util.Calendar;

public class ControlledExperiment {

    /**
     * name to give to the resulting .dot-file and .pdf-file
     * - extensions are added automatically
     * - the number of the hypothesis gets added automatically
     */
    public static String FINAL_MODEL_FILENAME = "results/learnedModel",
            INTERMEDIATE_HYPOTHESIS_FILENAME = "results/hypothesis",
            ERROR_HYPOTHESIS_FILENAME = "results/hyp.before.crash.dot";


    // for every iteration
    /**
     * For controlled experiments only: store every hypotheses as a file. Useful for
     * 'debugging' if the learner does not terminate (hint: the TTT-algorithm
     * produces many hypotheses).
     */
    public  boolean saveAllHypotheses = true;


    private final LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner;
    private final EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle;
    private final MonitoredSUL<String,String> monitoredSUL;
    private final Alphabet<String> alphabet;

    /**
     * More detailed experiment.example of running a learning experiment. Starts learning, and
     * then loops testing, and if counterexamples are found, refining again. Also
     * prints some statistics about the experiment
     *
     * @param learner        learner Learning algorithm, wrapping the SUL
     * @param equivalenceOracle       Testing algorithm, wrapping the SUL
     * @param monitoredSUL   A SUL monitored for none-determinisme which keeps counter for the
     *                       number of symbols and for the number of resets that have been sent to
     *                       the SUL (for statistics)
     * @param inputAlphabet       Input alphabet
     * @throws Exception
     */
    public ControlledExperiment(LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner,
                                EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle,
                                MonitoredSUL<String,String> monitoredSUL, Alphabet<String> inputAlphabet) {

        this.learner=learner;
        this.equivalenceOracle=equivalenceOracle;
        this.monitoredSUL= monitoredSUL;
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

                // Search for CE
                DefaultQuery<String, Word<String>> ce = equivalenceOracle.findCounterExample(learner.getHypothesisModel(),
                        alphabet);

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


                if (ce == null) {
                    // No counterexample found, stop learning
                    System.out.println("\nFinished learning!");
                    Util.produceOutput(FINAL_MODEL_FILENAME, learner.getHypothesisModel(), alphabet, true);
                    break;
                } else {
                    // Counterexample found, rinse and repeat
                    System.out.println();
                    stage++;
                    learner.refineHypothesis(ce);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                Util.produceOutput(ERROR_HYPOTHESIS_FILENAME, learner.getHypothesisModel(), alphabet, true);
            } catch (Exception ne) {
                ne.printStackTrace();
            }
        }
    }


}
