<h1>learning project</h1>
<h2>Section 1</h2>
<h3>Q1</h3>

We test them on the folllowing inputs: (10ct 10ct 10ct 10ct 10ct) (5ct 5ct 5ct 5ct 5ct 5ct 5ct 5ct) (5ct 10ct 10 ct 10ct 10ct snickers mars mars) 

|method|g0|g1|g2|g3|learned states|
|--|--|--|--|--|--|
|L*|125/400|328/1494|811/4747|1396/9540|11|
|L#|5/5|27/144|66/421|92/634|10|
|riv|5/5|56/271|131/848|220/1554|10|
|TTT|5/5|93/389|176/758|247/1242|10|


 - We take L* as basis for the comparison which completed learning the model after 3 counterexamples
 - L# takes less membership queries but more equivalence queries then L#
 - RivestSchapire and TTT has very similair performance to L# but seems to take some more membership queries in additon. This most likely is by some overhead or small implementation diffrences.
<h3>Q2</h3>
L* because it was the first one, afterwards the choice was not nessiserly bad as it seemed to require a lower amount of counter examples. The counter examples are as provided above, and the corresponding result can be found in the "reports_results/L*" folder.
<h3>Q3</h3>
eleven states coresponding to all values and one for the 2 diffrent states of 35ct (can add more money or not)
<h3>Q4</h3>
We have chosen to use L# as it seems to have the lowest amount of symbols used to learn the model in practice as seen in question 1.
<h3>Q5</h3>

|method|counterexample|membership queries|symbols|learned states|time(s)|
|--|--|--|--|--|--|
|Random walk|5| 144|1269|10|125.79|
|Wmethod|8|30686|190588|11|18598.72|
|Wpmethod|10| 9202|57779|11|5484.41|


<h3>Q6</h3>

Depending on what is more importand random walk or wpmethod seems to be the best. randomwalk has a massivly better time performance, but wp method does learn the entire model instead of just most of it. This might be adjusteble by changing some paremeters tough.

<h2>Section 2</h2>

