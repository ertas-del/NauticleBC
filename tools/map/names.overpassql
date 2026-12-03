[out:json][timeout:600];
(
  nwr["place"~"^(city|town|village|hamlet|island|islet|archipelago|locality)$"]["name"](47.47,-136.53,56.17,-121.83);
  nwr["natural"~"^(bay|cape|strait|peninsula|beach|reef|shoal|spit|bare_rock)$"]["name"](47.47,-136.53,56.17,-121.83);
  nwr["water"~"^(lagoon|bay)$"]["name"](47.47,-136.53,56.17,-121.83);
);
out tags center bb qt;
