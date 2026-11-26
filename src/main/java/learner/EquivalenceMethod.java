package learner;

/**
 * The testing algorithms. Random walk is the simplest, but may perform badly on
 * large models: the chance of hitting a hard-to-reach transition is very small.
 * WMethod and WpMethod are smarter. With UserQueries, the user acts as
 * equivalence oracle: have a look at the hypothesis, and try to think of one.
 */
public enum EquivalenceMethod {
    RandomWalk, WMethod, WpMethod, UserQueries
}
