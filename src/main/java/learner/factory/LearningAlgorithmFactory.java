package learner.factory;

import com.google.common.collect.Lists;
import de.learnlib.acex.AcexAnalyzers;
import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.algorithm.kv.mealy.KearnsVaziraniMealy;
import de.learnlib.algorithm.lsharp.LSharpMealy;
import de.learnlib.algorithm.lsharp.LSharpMealyBuilder;
import de.learnlib.algorithm.lstar.ce.ObservationTableCEXHandlers;
import de.learnlib.algorithm.lstar.closing.ClosingStrategies;
import de.learnlib.algorithm.lstar.mealy.ExtensibleLStarMealy;
import de.learnlib.algorithm.ttt.mealy.TTTLearnerMealy;
import de.learnlib.oracle.MembershipOracle;
import de.learnlib.oracle.membership.SULAdaptiveOracle;
import de.learnlib.oracle.membership.SULOracle;
import de.learnlib.sul.SUL;
import learner.EquivalenceMethod;
import learner.LearningMethod;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

public class LearningAlgorithmFactory {
    private final SUL<String, String> sul;
    private final Alphabet<String> alphabet;

    /**
     * The type of learning algoritm created
     */
    public LearningMethod method = LearningMethod.LStar;


    public LearningAlgorithmFactory( Alphabet<String> alphabet, SUL<String,String> sul) {
      this.alphabet=alphabet;
      this.sul=sul;
    }

    public LearningAlgorithm<MealyMachine<?, String, ?, String>, String, Word<String>> create() {

        MembershipOracle.MealyMembershipOracle<String, String> sulOracle = new SULOracle<String, String>(sul);
        switch (this.method) {
            case LStar:
                return new ExtensibleLStarMealy<String, String>(alphabet, sulOracle, Lists.<Word<String>>newArrayList(),
                        ObservationTableCEXHandlers.CLASSIC_LSTAR, ClosingStrategies.CLOSE_SHORTEST);
            case RivestSchapire:
                return new ExtensibleLStarMealy<String, String>(alphabet, sulOracle, Lists.<Word<String>>newArrayList(),
                        ObservationTableCEXHandlers.RIVEST_SCHAPIRE, ClosingStrategies.CLOSE_SHORTEST);
            case TTT:
                return new TTTLearnerMealy<String, String>(alphabet, sulOracle, AcexAnalyzers.LINEAR_FWD);
            case KearnsVazirani:
                return new KearnsVaziraniMealy<String, String>(alphabet, sulOracle, false, AcexAnalyzers.LINEAR_FWD);
            case LSharp:
                // next class implement AdaptiveMembershipOracle<String, String>
                SULAdaptiveOracle<String, String> adaptiveOracle =
                        new SULAdaptiveOracle<>(sul);
                LSharpMealy<String, String> learner =
                        new LSharpMealyBuilder<String, String>()
                                .withAlphabet(alphabet)
                                .withOracle(adaptiveOracle)
                                .create();
                return learner;
            default:
                throw new RuntimeException("No learner selected");
        }
    }
}
