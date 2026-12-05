from generate_plated_steel_textures import ASSETS, read_png, write_png

FAMILY = ASSETS / "textures/block/galvanized_steel/corrugated"
BAND_START = 28


def generate():
    for suffix in ("", "_90", "_180", "_270"):
        name = f"corrugated_galvanized_steel{suffix}"
        rows = read_png(FAMILY / f"{name}.png")
        assert len(rows) == len(rows[0]) == 32
        upper_edge = rows[0]
        lower_edge = rows[BAND_START - 1]
        band_height = len(rows) - BAND_START

        # Continue each rib in its own column. Blending into the upper edge
        # softens the transition where stacked panels meet.
        for step in range(1, band_height + 1):
            rows[BAND_START + step - 1] = [
                bytes((a * (band_height - step) + b * step + band_height // 2) // band_height
                      for a, b in zip(lower, upper))
                for lower, upper in zip(lower_edge, upper_edge)
            ]
        write_png(FAMILY / f"{name}_continuous.png", rows)


if __name__ == "__main__":
    generate()
