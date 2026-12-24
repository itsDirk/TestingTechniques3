All relevant results and learned models for questions 1 through 10 as well as the source code can be viewed on our public [Git repository](https://github.com/itsDirk/TestingTechniques3), in the `assignment/report-results` and `src/main/java` directories respectively. Question 11 was not attempted.
# Chocolate bar machine
## Question 1
We test them on the following inputs: 
- 10ct, 10ct, 10ct, 10ct, 10ct
- 5ct, 5ct, 5ct, 5ct, 5ct, 5ct, 5ct, 5ct
- 5ct, 10ct, 10ct, 10ct, 10ct, snickers, mars, mars

| Method | g0      | g1       | g2       | g3        | Learned states |
| ------ | ------- | -------- | -------- | --------- | -------------- |
| L*     | 125/400 | 328/1494 | 811/4747 | 1396/9540 | 11             |
| L#     | 5/5     | 27/144   | 66/421   | 92/634    | 10             |
| Riv    | 5/5     | 56/271   | 131/848  | 220/1554  | 10             |
| TTT    | 5/5     | 93/389   | 176/758  | 247/1242  | 10             |

We found the following by using the different learning methods:
1. We take L* as basis for the comparison, which completed learning the model after 3 counterexamples
2. Running L# requires less membership queries than L*, but more equivalence queries
3. RivestShapire has similar performance to L#, but does seem to take a few less membership queries, which might be the result of different answers to the equivalence queries
4. TTT also performs similar to L# in terms of membership queries, but yields a significantly different hypothesis
## Question 2
We chose L* because it was the first learning method and seemed the easiest. This was turned out afterwards to not have been a bad choice, as it seemed to require a lower number of counter examples.
## Question 3
We found that 11 total states correspond to all values and one for the 2 different states of *35ct*. We can still insert more coins, but this doesn't affect the result.
## Question 4
We have chosen to use L#, as it seems to have the lowest number of symbols that are required to learn the model in practice, as seen in [[#Question 1]].
## Question 5
| Method        | Counterexample | Membership<br>queries | Symbols | Learned<br>states | Time (s) |
| ------------- | -------------- | --------------------- | ------- | ----------------- | -------- |
| `Random walk` | 5              | 144                   | 1269    | 10                | 125.79   |
| `Wmethod`     | 8              | 30686                 | 190588  | 11                | 18598.72 |
| `Wpmethod`    | 10             | 9202                  | 57779   | 11                | 5484.41  |
## Question 6
Depending on what is more important, `random walk` or `wpmethod` seem to be the best. `random walk` has much better time performance, but `wpmethod` actually succeeds in learning the entire model, unlike `random walk` which only seems to learn the majority of it. Though this could be the result of suboptimal parameters.
# Bounded Retransmission Protocol
## Question 7
With some educated guesswork, we found that using a `chanceOfResetting=0.2` and a `numberOfSymbols=75000`, we could consistently find all necessary output symbols for most implementations with minimal overshooting.
## Question 8
We found that no matter the parameter size, we were never able to learn the 5th implementation completely as we would always miss `OCONF_2`.
## Question 9
| Manufacturer implementation | Equal to<br>reference<br>model? | Counterexample<br>(if unequal)                                                                   | Expected<br>output                                                                                                                | Found<br>output                                                                                                                          |
| --------------------------- | ------------------------------- | ------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `BRP_implementation1`       | No                              | `IREQ_0_0_0`<br>`ITIMEOUT`                                                                       | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`                                                                                              | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_1_0`                                                                                                     |
| `BRP_implementation2`       | No                              | `IREQ_0_0_0`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`               | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`              | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OCONF_0`                            |
| `BRP_implementation3`       | Yes                             | N/A                                                                                              | N/A                                                                                                                               | N/A                                                                                                                                      |
| `BRP_implementation4`       | No                              | `IREQ_0_0_0`<br>`IACK IACK`                                                                      | `OFRAME_1_0_0_0`<br>`OFRAME_0_0_1_0`<br>`OFRAME_0_1_0_0`                                                                          | `OFRAME_1_0_0_0`<br>`OFRAME_0_0_1_0`<br>`OFRAME_1_0_0_0`                                                                                 |
| `BRP_implementation5`       | No                              | `IREQ_0_0_0`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT`<br>`ITIMEOUT` | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OCONF_0` | `OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_1_0_0_0` |
| `BRP_implementation6`       | No                              | `IREQ_1_1_0`<br>`IACK IACK`<br>(hypothesis0)<br>`IREQ_0_0_1`<br>`IACK IACK`<br>(hypotheses1/2)   | `OFRAME_1_0_0_1`<br>`OFRAME_0_0_1_1`<br>`OFRAME_0_1_0_0`<br>`OFRAME_1_0_0_0`<br>`OFRAME_0_0_1_0`<br>`OFRAME_0_1_0_1`              | `OFRAME_1_0_0_1`<br>`OFRAME_0_0_1_1`<br>`OFRAME_0_1_0_1`<br>`OFRAME_1_0_0_0`<br>`OFRAME_0_0_1_0`<br>`OFRAME_0_1_0_0`                     |
# Matrix
## Question 10
We used the given property as is, for a single user knocking on a single room:
```text
[]((input=="roomMembership_user-1_room-1" && output=="invite")
    -> X(input=="knockRoom_user-1_room-1" -> output=="200"))
```

The SUL maps the `roomMembership_user-1_room-1` to a query to Synapse's admin room-state endpoint, which returns the user's membership. `knockRoom_user-1_room-1` is mapped to a knock request made by a non-admin test user, which returns some HTTP status code. Before each query, the SUL resets environment by creating an invite-only room and inviting the test user, so that every run can start in the `invite`-state.

We were able to find a counterexample which was replayed on a local instance of Synapse:
```text
Inputs : roomMembership_user-1_room-1 knockRoom_user-1_room-1
Outputs: invite 403
```

The user here is invited, but knocking returns a 403 instead of a 200. Synapse therefore violates the property and by extension contradicts the state diagram in section 8.5. Given that invited users cannot knock in Matrix, section 8.5.1.1 is followed. 
