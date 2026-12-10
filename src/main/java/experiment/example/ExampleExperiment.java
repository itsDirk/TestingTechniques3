package experiment.example;

import learner.*;
import learner.experiment.ControlledExperiment;
import learner.factory.EquivalenceOracleFactory;
import learner.factory.LearningAlgorithmFactory;
import learner.monitoredsul.MonitoredSUL;
import learner.sul.SocketSUL;

import com.google.common.collect.ImmutableSet;
import de.learnlib.algorithm.LearningAlgorithm;
import de.learnlib.oracle.EquivalenceOracle;
import de.learnlib.sul.SUL;
import net.automatalib.alphabet.Alphabet;
import net.automatalib.alphabet.impl.GrowingMapAlphabet;
import net.automatalib.automaton.transducer.MealyMachine;
import net.automatalib.word.Word;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Collection;

/**
 * Created by Harco Kuppens on 1-12-25.
 */
public class ExampleExperiment {
    /**
     * Example of how to call a learner in a simple way with this class. Learns the ExampleSUL.
     * @param args
     * @throws IOException
     */
    public static void main(String [] args) throws IOException {

        // create the input alphabet
        // Collection<String> inputs = ImmutableSet.of("a", "b", "c");
        Collection<String> inputs = ImmutableSet.of("IACK", "IREQ_0_0_0", "IREQ_0_0_1", "IREQ_0_1_0", "IREQ_0_1_1", "IREQ_1_0_0", "IREQ_1_0_1", "IREQ_1_1_0", "IREQ_1_1_1", "ISENDFRAME", "ITIMEOUT");
        Alphabet<String> inputAlphabet = new GrowingMapAlphabet<String>(inputs);

        // Load the actual SUL-class
        // For a SUL over a socket, use the SocketSUL-class
        // You can also program an own SUL-class if you extend SUL<String,String> (or SUL<S,T> in
        // general, with S and T the input and output types - but this class assumes strings)
        // SUL<String,String> sul = new ExampleSUL();
        SUL<String,String> sul = new SocketSUL(InetAddress.getLoopbackAddress(), 7892, true, "reset");

        // monitor the sul for determinism and counting inputs and resets
        MonitoredSUL<String,String> monitoredSul;
        monitoredSul = new MonitoredSUL<String,String>(sul);

        // uses learning factory class to create learner
        LearningAlgorithmFactory learnerFactory = new LearningAlgorithmFactory(inputAlphabet,monitoredSul);
        // choose a specify type of learning method
        learnerFactory.method=LearningMethod.LStar;

        // use equivalence factory class to create equivalence Oracle
        EquivalenceOracleFactory equivalenceOracleFactory = new EquivalenceOracleFactory(inputAlphabet,monitoredSul);
        // choose a specify type of equivalence oracle and tune some params in the factory for the chosen equivalence oracle
        equivalenceOracleFactory.method=EquivalenceMethod.RandomWalk;
        equivalenceOracleFactory.randomWalk_chanceOfResetting=0.2;
        //equivalenceOracleFactory.randomWalk_numberOfSymbols=1000;


        // run ControlledExperiment for detailed statistics, runSimpleExperiment for just the result
        ControlledExperiment controlledExperiment =new ControlledExperiment(
                learnerFactory.create(), equivalenceOracleFactory.create(), monitoredSul, inputAlphabet);
        // tune experiment
        controlledExperiment.saveAllHypotheses = true;
        controlledExperiment.run();

//        // run SimpleExperiment (no detailed statistics)
//        SimpleExperiment simpleExperiment =new SimpleExperiment(learnerFactory.create(), equivalenceOracleFactory.create(), monitoredSul, inputAlphabet);
//        simpleExperiment.run();

    }
}
