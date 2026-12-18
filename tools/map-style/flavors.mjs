// The colours of the map in each mode of the app (decision 0030): Protomaps decides what is drawn, and these values
// only replace its colours. The labels are darker or lighter than those of Protomaps, so they read at a glance.

import { namedFlavor } from "@protomaps/basemaps";

function sameColour(colour, names) {
  return Object.fromEntries(names.map((name) => [name, colour]));
}

const LEVELS = ["tunnel", "bridges"];
const MAIN_ROADS = ["link", "major"];
const SMALL_ROADS = ["other", "minor"];
const onEveryLevel = (roads, suffix = "") => LEVELS.flatMap((level) => roads.map((road) => `${level}_${road}${suffix}`));

// Catppuccin Mocha (MIT), and blends of its colours for water, parks and buildings.
const RICE = {
  ...namedFlavor("dark"),
  background: "#11111b",
  earth: "#181825",
  ...sameColour("#1f2b2c", ["park_a", "park_b", "wood_a", "wood_b", "scrub_a", "scrub_b", "zoo"]),
  ...sameColour("#1e1e2e", ["industrial", "pedestrian", "aerodrome", "military", "glacier"]),
  hospital: "#33222f",
  school: "#2a2533",
  ...sameColour("#2b2a30", ["sand", "beach"]),
  water: "#293248",
  ...sameColour("#313244", ["runway", "pier", "other", "minor_service", "minor_b"]),
  ...sameColour("#3a3c50", ["minor_a", "link"]),
  major: "#45475a",
  highway: "#585b70",
  ...sameColour("#2a2b3c", [...onEveryLevel(SMALL_ROADS), "tunnel_link", "tunnel_major", "tunnel_highway"]),
  ...sameColour("#45475a", ["bridges_link", "bridges_major"]),
  bridges_highway: "#585b70",
  ...sameColour("#11111b", [
    "minor_service_casing",
    "minor_casing",
    "link_casing",
    "major_casing_early",
    "major_casing_late",
    "highway_casing_early",
    "highway_casing_late",
    ...onEveryLevel([...SMALL_ROADS, ...MAIN_ROADS, "highway"], "_casing"),
  ]),
  buildings: "#26263a",
  railway: "#585b70",
  boundaries: "#7f849c",
  ...sameColour("#a6adc8", ["roads_label_minor", "address_label", "subplace_label", "state_label", "country_label"]),
  roads_label_major: "#bac2de",
  city_label: "#cdd6f4",
  ocean_label: "#89b4fa",
  ...sameColour("#11111b", [
    "roads_label_minor_halo",
    "roads_label_major_halo",
    "address_label_halo",
    "subplace_label_halo",
    "city_label_halo",
    "state_label_halo",
  ]),
  pois: {
    blue: "#89b4fa",
    green: "#a6e3a1",
    lapis: "#b4befe",
    pink: "#f5c2e7",
    red: "#f38ba8",
    slategray: "#a6adc8",
    tangerine: "#fab387",
    turquoise: "#94e2d5",
  },
  landcover: {
    grassland: "rgba(31, 43, 44, 1)",
    barren: "rgba(43, 42, 48, 1)",
    urban_area: "rgba(30, 30, 46, 1)",
    farmland: "rgba(28, 36, 40, 1)",
    glacier: "rgba(49, 50, 68, 1)",
    scrub: "rgba(31, 40, 42, 1)",
    forest: "rgba(30, 46, 44, 1)",
  },
};

// Warm paper with pastel water, parks and main roads.
const DIORAMA = {
  ...namedFlavor("light"),
  background: "#e9dfcd",
  earth: "#f7f0e1",
  ...sameColour("#dfe6c6", ["park_a", "scrub_a", "zoo"]),
  ...sameColour("#d2dfb6", ["park_b", "scrub_b", "wood_a"]),
  wood_b: "#c8d7a9",
  hospital: "#f6ddd6",
  school: "#f3e6cf",
  ...sameColour("#ebe3d3", ["industrial", "aerodrome", "military"]),
  ...sameColour("#f1e7d3", ["pedestrian", "pier"]),
  glacier: "#fbfaf5",
  ...sameColour("#f5e6bf", ["sand", "beach"]),
  water: "#b5d6e3",
  ...sameColour("#fffdf8", ["runway", "other", "minor_service", "minor_a", "minor_b", "link"]),
  major: "#fff1d2",
  highway: "#fbe2b4",
  ...sameColour("#efe6d5", onEveryLevel([...SMALL_ROADS, ...MAIN_ROADS, "highway"]).filter((n) => n.startsWith("tunnel"))),
  ...sameColour("#fffdf8", ["bridges_other", "bridges_minor", "bridges_link"]),
  bridges_major: "#fff1d2",
  bridges_highway: "#fbe2b4",
  ...sameColour("#e0d3bd", [
    "minor_service_casing",
    "minor_casing",
    "link_casing",
    ...onEveryLevel([...SMALL_ROADS, "link"], "_casing"),
  ]),
  ...sameColour("#dcc59b", [
    "major_casing_early",
    "major_casing_late",
    "highway_casing_early",
    "highway_casing_late",
    ...onEveryLevel(["major", "highway"], "_casing"),
  ]),
  buildings: "#e6d9c3",
  railway: "#a39580",
  boundaries: "#857763",
  ...sameColour("#5f5446", ["roads_label_minor", "roads_label_major", "address_label", "subplace_label"]),
  ...sameColour("#5f5446", ["state_label", "country_label"]),
  city_label: "#3a3128",
  ocean_label: "#1f4e6b",
  ...sameColour("#fffdf8", [
    "roads_label_minor_halo",
    "roads_label_major_halo",
    "address_label_halo",
    "subplace_label_halo",
    "city_label_halo",
    "state_label_halo",
  ]),
  pois: {
    blue: "#1f6288",
    green: "#2f6b3a",
    lapis: "#2b5f8a",
    pink: "#9a3372",
    red: "#a8322a",
    slategray: "#5f5070",
    tangerine: "#8a4b08",
    turquoise: "#0a656d",
  },
  landcover: {
    grassland: "rgba(223, 230, 198, 1)",
    barren: "rgba(245, 230, 191, 1)",
    urban_area: "rgba(235, 227, 211, 1)",
    farmland: "rgba(232, 234, 205, 1)",
    glacier: "rgba(251, 250, 245, 1)",
    scrub: "rgba(220, 226, 190, 1)",
    forest: "rgba(206, 220, 176, 1)",
  },
};

/** The flavor of each style file. The file names are also those of the icon sprites of Protomaps. */
export const FLAVORS = { light: DIORAMA, dark: RICE };
