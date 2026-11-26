package learner.experiment;

import java.util.function.Consumer;

import de.learnlib.oracle.PropertyOracle;
import de.learnlib.query.DefaultQuery;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.common.util.Pair;
import net.automatalib.word.Word;

public class MealyCallbackPropertyOracle<I, O, P>
        extends CallbackPropertyOracle<I, MealyMachine<?, I, ?, O>, P, Word<O>>
        implements PropertyOracle.MealyPropertyOracle<I, O, P> {

    public MealyCallbackPropertyOracle(
            String label,
            PropertyOracle.MealyPropertyOracle<I, O, P> delegate,
            Consumer<Pair<String, DefaultQuery<I, Word<O>>>> onDisproved) {
        super(label, delegate, onDisproved);
    }
}
