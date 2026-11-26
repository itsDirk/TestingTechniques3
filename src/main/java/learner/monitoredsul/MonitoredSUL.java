package learner.monitoredsul;

import de.learnlib.filter.statistic.Counter;
import de.learnlib.filter.statistic.sul.CounterSUL;
import de.learnlib.sul.SUL;

public class MonitoredSUL<I,O> implements SUL<I,O>{
    private CounterSUL<I,O> counterSUL;


    public MonitoredSUL(SUL<I,O> sul) {
        // Wrap the SUL in a detector for non-determinism
        SUL<I,O> nonDetSul = new NonDeterminismCheckingSUL<I,O>(sul);

        // Wrap the SUL in a counter for inputs amd resets
        this.counterSUL = new CounterSUL<I,O>(nonDetSul);
    }

    public Counter getNrSymbols() {
        return counterSUL.getSymbolCounter();
    }

    public Counter getNrResets() {
        return counterSUL.getResetCounter();
    }

    @Override
    public void pre() {
        counterSUL.pre();
    }

    @Override
    public void post() {
        counterSUL.post();
    }

    @Override
    public O step(I in) {
        return counterSUL.step(in);
    }
}
