package learner.factory;

import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.oracle.MembershipOracle;
import de.learnlib.oracle.equivalence.MealyWMethodEQOracle;
import de.learnlib.oracle.equivalence.MealyWpMethodEQOracle;
import de.learnlib.oracle.equivalence.mealy.RandomWalkEQOracle;
import de.learnlib.oracle.membership.SULOracle;
import de.learnlib.sul.SUL;
import learner.EquivalenceMethod;
import learner.equivalenceoracle.UserEQOracle;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

import java.util.Random;

public class EquivalenceOracleFactory {
    private final SUL<String, String> sul;
    private final Alphabet<String> alphabet;

    /**
     * The type of equivalence oracle created
     */
    public EquivalenceMethod method = EquivalenceMethod.RandomWalk;

    /**
     * For random walk, the chance to reset after every input
     */
    public  double randomWalk_chanceOfResetting = 0.1;
    /**
     * For random walk, the number of symbols that is tested in total (maybe with
     * resets in between).
     */
    public  int randomWalk_numberOfSymbols = 300;
    /**
     * For random walk, the seed used to start the random walk method
     */
    private long randomWalk_seed=123456l;


    /**
     * MaxDepth-parameter for W-method. This acts as the parameter 'n'
     * for an n-complete test suite. Typically not larger than 3. Decrease for
     * quicker runs.
     */
    public int wMethod_maxDepth = 2;

    /**
     * MaxDepth-parameter for Wp-method. This acts as the parameter 'n'
     * for an n-complete test suite. Typically not larger than 3. Decrease for
     * quicker runs.
     */
    public int wpMethod_maxDepth = 2;


    public EquivalenceOracleFactory(Alphabet<String> alphabet, SUL<String,String> sul) {
        this.alphabet=alphabet;
        this.sul=sul;
    }

    public EquivalenceOracle<MealyMachine<?, String, ?, String>, String, Word<String>>  create() {

        MembershipOracle.MealyMembershipOracle<String, String> sulOracle = new SULOracle<String, String>(sul);
        switch (this.method) {
            // simplest method, but doesn't perform well in practice, especially for large
            // models
            case RandomWalk:
                return new RandomWalkEQOracle<String, String>(sul, this.randomWalk_chanceOfResetting, this.randomWalk_numberOfSymbols, true,
                        new Random(this.randomWalk_seed));
            // Other methods are somewhat smarter than random testing: state coverage,
            // trying to distinguish states, etc.
            case WMethod:
                return new MealyWMethodEQOracle<String, String>(sulOracle, this.wMethod_maxDepth);
            case WpMethod:
                return new MealyWpMethodEQOracle<String, String>(sulOracle, this.wpMethod_maxDepth);
            case UserQueries:
                return new UserEQOracle(sul);
            default:
                throw new RuntimeException("No equivalence oracle selected!");
        }
    }
}
