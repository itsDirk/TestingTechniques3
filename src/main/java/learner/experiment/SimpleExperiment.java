package learner.experiment;

import learner.util.Util;
import learner.monitoredsul.MonitoredSUL;
import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.util.Experiment;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

import java.io.File;
import java.io.IOException;

public class SimpleExperiment {

    private final LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner;
    private final EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle;
    private final MonitoredSUL<String,String> monitoredSUL;
    private final Alphabet<String> alphabet;

    public static String FINAL_MODEL_FILENAME = "results/learnedModel";

    /**
	 * Simple experiment.example of running a learning experiment
	 *
	 * @param learner  Learning algorithm, wrapping the SUL
	 * @param equivalenceOracle Testing algorithm, wrapping the SUL
	 * @param inputAlphabet Input alphabet
	 */
    public SimpleExperiment(LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner,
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

	public  void run() {
		Experiment.MealyExperiment<String, String> experiment = new Experiment.MealyExperiment<String, String>(learner, equivalenceOracle, alphabet);
		experiment.run();
		System.out.println("Ran " + experiment.getRounds().getCount() + " rounds");
        try {
            Util.produceOutput(FINAL_MODEL_FILENAME, experiment.getFinalHypothesis(), alphabet, true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
