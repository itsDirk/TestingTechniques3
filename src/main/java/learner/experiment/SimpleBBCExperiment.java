package learner.experiment;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.oracle.BlackBoxOracle.MealyBlackBoxOracle;
import de.learnlib.oracle.EmptinessOracle.MealyEmptinessOracle;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.oracle.InclusionOracle.MealyInclusionOracle;
import de.learnlib.oracle.MembershipOracle.MealyMembershipOracle;
import de.learnlib.oracle.PropertyOracle.MealyPropertyOracle;
import de.learnlib.oracle.emptiness.MealyBFEmptinessOracle;
import de.learnlib.oracle.equivalence.EQOracleChain;
import de.learnlib.oracle.equivalence.MealyBFInclusionOracle;
import de.learnlib.oracle.equivalence.MealyCExFirstOracle;
import de.learnlib.oracle.membership.SULOracle;
import de.learnlib.oracle.property.MealyFinitePropertyOracle;
import de.learnlib.query.DefaultQuery;
import de.learnlib.util.Experiment;
import learner.monitoredsul.MonitoredSUL;
import learner.util.Util;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.common.util.Pair;
import net.automatalib.modelchecker.ltsmin.monitor.LTSminMonitorIOBuilder;
import net.automatalib.modelchecking.ModelChecker.MealyModelChecker;
import net.automatalib.word.Word;

public class SimpleBBCExperiment {

    private final LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner;
    private final MealyModelChecker<String, String, String, MealyMachine<?, String, ?, String>> modelChecker;
    private final MealyMembershipOracle<String, String> membershipOracle;
    private final MealyInclusionOracle<String, String> inclusionOracle;
    MealyEmptinessOracle<String, String> emptinessOracle;
    private final EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle;
    private final Alphabet<String> alphabet;

    public static String FINAL_MODEL_FILENAME = "results/learnedModel";
    public static String ERROR_HYPOTHESIS_FILENAME = "results/hyp.before.crash.dot";

    /**
	 * Simple experiment.example of running a black-box checking experiment
	 *
     * @param propertyLTLStrings Mapping from property labels to LTL strings
	 * @param learner  Learning algorithm, wrapping the SUL
     * @param equivalenceOracle Testing algorithm, wrapping the SUL
     * @param propertyViolationCallback Callback for disproven properties
     * @param monitoredSUL SUL
	 * @param inputAlphabet Input alphabet
	 */
    public SimpleBBCExperiment(Map<String, String> propertyLTLStrings,
                                    LearningAlgorithm<MealyMachine<?, String,?, String>, String, Word<String>> learner,
                                    EquivalenceOracle<MealyMachine<?, String,?, String>, String, Word<String>> equivalenceOracle,
                                    Consumer<Pair<String, DefaultQuery<String, Word<String>>>> propertyViolationCallback,
                                    MonitoredSUL<String,String> monitoredSUL, Alphabet<String> inputAlphabet) {

            this.learner=learner;

            this.modelChecker=new LTSminMonitorIOBuilder<String, String>()
                .withString2Input(Function.identity())
                .withString2Output(Function.identity())
                .create();
            this.membershipOracle=new SULOracle<>(monitoredSUL);
            
            this.inclusionOracle = new MealyBFInclusionOracle<>(this.membershipOracle, 1.0);
            this.emptinessOracle = new MealyBFEmptinessOracle<>(this.membershipOracle, 1.0);

            this.alphabet=inputAlphabet;


            // instantiate property oracles
            List<MealyCallbackPropertyOracle<String, String, String>> propOracles = new ArrayList<>();
            for (Map.Entry<String, String> propLabelToLTL: propertyLTLStrings.entrySet()) {
                String label = propLabelToLTL.getKey();
                String ltl = propLabelToLTL.getValue();

                MealyPropertyOracle<String, String, String> basePropOracle =
                    new MealyFinitePropertyOracle<>(ltl, this.inclusionOracle, this.emptinessOracle, this.modelChecker);
                MealyCallbackPropertyOracle<String, String, String> propOracle =
                    new MealyCallbackPropertyOracle(label, basePropOracle, propertyViolationCallback);

                propOracles.add(propOracle);
            }

            // create and set the equivalenceOracle as a wrapper for the provided equivalence
            // oracle and the properties
            MealyBlackBoxOracle<String, String> bbcOracle =
            new MealyCExFirstOracle<>(propOracles);
            this.equivalenceOracle =
                new EQOracleChain<>(
                    bbcOracle,
                    equivalenceOracle);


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
		Experiment.MealyExperiment<String, String> experiment = new Experiment.MealyExperiment<>(learner, equivalenceOracle, alphabet);
		experiment.run();
		System.out.println("Ran " + experiment.getRounds().getCount() + " rounds");
        try {
            Util.produceOutput(FINAL_MODEL_FILENAME, experiment.getFinalHypothesis(), alphabet, true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
