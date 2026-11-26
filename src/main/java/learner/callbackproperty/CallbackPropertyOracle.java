package learner.experiment;

import java.util.Collection;
import java.util.function.Consumer;

import org.checkerframework.checker.nullness.qual.Nullable;

import de.learnlib.oracle.PropertyOracle;
import de.learnlib.query.DefaultQuery;
import net.automatalib.automaton.concept.Output;
import net.automatalib.common.util.Pair;

public class CallbackPropertyOracle<I, A extends Output<I, D>, P, D>
        implements PropertyOracle<I, A, P, D> {

    private final String label;
    private final PropertyOracle<I, A, P, D> delegate;
    private final Consumer<Pair<String, DefaultQuery<I, D>>> onDisproved;

    public CallbackPropertyOracle(
            String label,
            PropertyOracle<I, A, P, D> delegate,
            Consumer<Pair<String, DefaultQuery<I, D>>> onDisproved) {
        this.label = label;
        this.delegate = delegate;
        this.onDisproved = onDisproved;
    }

    @Override
    public @Nullable DefaultQuery<I, D> disprove(A hypothesis, Collection<? extends I> inputs) {
        DefaultQuery<I, D> ce = delegate.disprove(hypothesis, inputs);
        if (ce != null) {
            onDisproved.accept(Pair.of(this.label, ce));
        }
        return ce;
    }

    @Override
    public @Nullable DefaultQuery<I, D> doFindCounterExample(A hypothesis, Collection<? extends I> inputs) {
        return delegate.doFindCounterExample(hypothesis, inputs);
    }

    @Override
    public P getProperty() {
        return delegate.getProperty();
    }

    @Override
    public boolean isDisproved() {
        return delegate.isDisproved();
    }

    @Override
    public @Nullable DefaultQuery<I, D> getCounterExample() {
        return delegate.getCounterExample();
    }
}
