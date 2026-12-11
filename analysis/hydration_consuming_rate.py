import math

T_SHIFT = -0.8
T_SCALE = 1.0
T_MODIFIER = 1.0
T_CONSTANT = 0.0
T_MAX = 5.0
T_MIN = 0.3

R_SHIFT = -0.5
R_SCALE = 1.5
R_MODIFIER = 1.0
R_CONSTANT = 0.0
R_MAX = 5.0
R_MIN = 0.3

def modifierT(t: float) -> float:
    t = (t + T_SHIFT) * T_SCALE
    t = math.pow(t, 2) * T_MODIFIER + T_CONSTANT
    if t > T_MAX:
        return T_MAX
    if t < T_MIN:
        return T_MIN
    return t



def modifierR(r: float) -> float:
    r = (r + R_SHIFT) * R_SCALE
    r = math.exp(r) * R_MODIFIER + R_CONSTANT
    if r > R_MAX:
        return R_MAX
    if r < R_MIN:
        return R_MIN
    return r

def caculateRate(t: float, r: float) -> float:
    return modifierT(t) / modifierR(r)

# (name, dimension, temperature, downfall)
# Minecraft Java Edition 1.20.1 vanilla values, from the Minecraft Wiki
# "Biome" page, section "List of biome climates".
BIOMES: list[tuple[str, str, float, float]] = [
    ("ocean", "overworld", 0.5, 0.5),
    # ("deep_ocean", "overworld", 0.5, 0.5),
    # ("warm_ocean", "overworld", 0.5, 0.5),
    # ("lukewarm_ocean", "overworld", 0.5, 0.5),
    # ("deep_lukewarm_ocean", "overworld", 0.5, 0.5),
    # ("cold_ocean", "overworld", 0.5, 0.5),
    # ("deep_cold_ocean", "overworld", 0.5, 0.5),
    # ("frozen_ocean", "overworld", 0.0, 0.5),
    # ("deep_frozen_ocean", "overworld", 0.5, 0.5),
    # ("mushroom_fields", "overworld", 0.9, 1.0),
    # ("jagged_peaks", "overworld", -0.7, 0.9),
    # ("frozen_peaks", "overworld", -0.7, 0.9),
    # ("stony_peaks", "overworld", 1.0, 0.3),
    # ("meadow", "overworld", 0.5, 0.8),
    # ("cherry_grove", "overworld", 0.5, 0.8),
    # ("grove", "overworld", -0.2, 0.8),
    # ("snowy_slopes", "overworld", -0.3, 0.9),
    # ("windswept_hills", "overworld", 0.2, 0.3),
    # ("windswept_gravelly_hills", "overworld", 0.2, 0.3),
    # ("windswept_forest", "overworld", 0.2, 0.3),
    ("forest", "overworld", 0.7, 0.8),
    # ("flower_forest", "overworld", 0.7, 0.8),
    # ("taiga", "overworld", 0.25, 0.8),
    # ("old_growth_pine_taiga", "overworld", 0.3, 0.8),
    # ("old_growth_spruce_taiga", "overworld", 0.25, 0.8),
    # ("snowy_taiga", "overworld", -0.5, 0.4),
    # ("birch_forest", "overworld", 0.6, 0.6),
    # ("old_growth_birch_forest", "overworld", 0.6, 0.6),
    # ("dark_forest", "overworld", 0.7, 0.8),
    ("jungle", "overworld", 0.95, 0.9),
    # ("sparse_jungle", "overworld", 0.95, 0.8),
    # ("bamboo_jungle", "overworld", 0.95, 0.9),
    ("river", "overworld", 0.5, 0.5),
    # ("frozen_river", "overworld", 0.0, 0.5),
    ("swamp", "overworld", 0.8, 0.9),
    # ("mangrove_swamp", "overworld", 0.8, 0.9),
    # ("beach", "overworld", 0.8, 0.4),
    # ("snowy_beach", "overworld", 0.05, 0.3),
    # ("stony_shore", "overworld", 0.2, 0.3),
    ("plains", "overworld", 0.8, 0.4),
    # ("sunflower_plains", "overworld", 0.8, 0.4),
    ("snowy_plains", "overworld", 0.0, 0.5),
    ("ice_spikes", "overworld", 0.0, 0.5),
    ("desert", "overworld", 2.0, 0.0),
    # ("savanna", "overworld", 2.0, 0.0),
    # ("savanna_plateau", "overworld", 2.0, 0.0),
    # ("windswept_savanna", "overworld", 2.0, 0.0),
    # ("badlands", "overworld", 2.0, 0.0),
    # ("wooded_badlands", "overworld", 2.0, 0.0),
    # ("eroded_badlands", "overworld", 2.0, 0.0),
    # ("deep_dark", "overworld", 0.8, 0.4),
    # ("dripstone_caves", "overworld", 0.8, 0.4),
    # ("lush_caves", "overworld", 0.5, 0.5),
    # ("the_void", "overworld", 0.5, 0.5),
    # --- Nether ---
    ("nether_wastes", "nether", 2.0, 0.0),
    # ("soul_sand_valley", "nether", 2.0, 0.0),
    # ("crimson_forest", "nether", 2.0, 0.0),
    # ("warped_forest", "nether", 2.0, 0.0),
    # ("basalt_deltas", "nether", 2.0, 0.0),
    # --- The End ---
    ("the_end", "end", 0.5, 0.5),
    # ("small_end_islands", "end", 0.5, 0.5),
    # ("end_midlands", "end", 0.5, 0.5),
    # ("end_highlands", "end", 0.5, 0.5),
    # ("end_barrens", "end", 0.5, 0.5),
]
# Output sections: (dimension key, display title)
DIMENSIONS: tuple[tuple[str, str], ...] = (
    ("overworld", "Overworld"),
    ("nether", "The Nether"),
    ("end", "The End"),
)

def printAllBiomeRates() -> None:
    """Print every biome grouped by dimension, sorted by rate ascending."""
    for key, title in DIMENSIONS:
        rows = [
            (name, t, r, caculateRate(t, r))
            for name, dimension, t, r in BIOMES
            if dimension == key
        ]
        rows.sort(key=lambda row: (row[3], row[0]))
        print(f"=== {title} ({len(rows)} biomes, rate ascending) ===")
        print(f"{'biome':<26} {'T':>6} {'parseT':>8} {'R':>6} {'parseR':>8} {'rate':>9}")
        print("-" * 69)
        for name, t, r, rate in rows:
            print(
                f"{name:<26} {t:>6.2f} {modifierT(t):>8.4f} "
                f"{r:>6.2f} {modifierR(r):>8.4f} {rate:>9.4f}"
            )
        print()
    unique_climates = {(t, r) for _, _, t, r in BIOMES}
    print(f"total {len(BIOMES)} biomes, {len(unique_climates)} unique (T, R) climates")

if __name__ == "__main__":
    printAllBiomeRates()