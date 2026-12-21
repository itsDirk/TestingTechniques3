package experiment.example;

import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.google.common.collect.ImmutableSet;

import de.learnlib.query.DefaultQuery;
import de.learnlib.sul.SUL;
import learner.EquivalenceMethod;
import learner.LearningMethod;
import learner.experiment.ControlledBBCExperiment;
import learner.factory.EquivalenceOracleFactory;
import learner.factory.LearningAlgorithmFactory;
import learner.monitoredsul.MonitoredSUL;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.GrowingMapAlphabet;
import net.automatalib.common.util.Pair;
import net.automatalib.word.Word;

public class ExampleBBCExperiment {

    /**
     * Example of how to call a learner in a simple way with this class. Learns the ExampleSUL.
     * @param args
     * @throws IOException
     */
    public static void main(String [] args) throws IOException {

        // The SUL prepares an invite-only room before each membership query.
        Collection<String> inputs = ImmutableSet.of(
                "roomMembership_user-1_room-1",
                "knockRoom_user-1_room-1");
        Alphabet<String> inputAlphabet = new GrowingMapAlphabet<>(inputs);

        // create safety properties encoded as Linear Temporal Logic (LTL) formulas
        Map<String, String> propertyLTLStrings = new HashMap<>();
        propertyLTLStrings.put("Invited users can knock",
                "[]((input==\"roomMembership_user-1_room-1\" && output==\"invite\") "
                        + "-> X(input==\"knockRoom_user-1_room-1\" -> output==\"200\"))");

        // define the callback for when a property counterexample is confirmed against the SUL
        Consumer<Pair<String, DefaultQuery<String, Word<String>>>> propertyViolationCallback = (labelCexPair) -> {
            String label = labelCexPair.getFirst();
            DefaultQuery<String, Word<String>> cex = labelCexPair.getSecond();

            System.out.println("SUL violates property " + label);
            System.out.println("  counterexample: " + cex.getInput());
            System.out.println("         outputs: " + cex.getOutput());
        };

        // Load the actual SUL-class
        // For a SUL over a socket, use the SocketSUL-class
        // You can also program an own SUL-class if you extend SUL<String,String> (or SUL<S,T> in
        // general, with S and T the input and output types - but this class assumes strings)
        SUL<String,String> sul = new SynapseKnockingSUL();

        // monitor the sul for determinism and counting inputs and resets
        MonitoredSUL<String,String> monitoredSul;
        monitoredSul = new MonitoredSUL<>(sul);

        // use learning factory class to create learner
        LearningAlgorithmFactory learnerFactory = new LearningAlgorithmFactory(inputAlphabet,monitoredSul);
        // choose a specify type of learning method
        learnerFactory.method=LearningMethod.LStar;

        // use equivalence factory class to create equivalence Oracle
        EquivalenceOracleFactory equivalenceOracleFactory = new EquivalenceOracleFactory(inputAlphabet,monitoredSul);
        // choose a specify type of equivalence oracle and tune some params in the factory for the chosen equivalence oracle
        equivalenceOracleFactory.method=EquivalenceMethod.RandomWalk;
        equivalenceOracleFactory.randomWalk_chanceOfResetting=0.2;
        //equivalenceOracleFactory.randomWalk_numberOfSymbols=1000;


        // run ControlledBBCExperiment for detailed statistics, runSimpleExperiment for just the result
        ControlledBBCExperiment controlledExperiment =new ControlledBBCExperiment(
                propertyLTLStrings,
                learnerFactory.create(), equivalenceOracleFactory.create(),
                propertyViolationCallback,
                monitoredSul, inputAlphabet);
        // tune experiment
        controlledExperiment.saveAllHypotheses = true;
        controlledExperiment.run();

        // // run SimpleBBCExperiment (no detailed statistics)
        // SimpleBBCExperiment simpleExperiment = new SimpleBBCExperiment(propertyLTLStrings, learnerFactory.create(), equivalenceOracleFactory.create(), propertyViolationCallback, monitoredSul, inputAlphabet);
        // simpleExperiment.run();
    }
}
