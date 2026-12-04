from generate_plated_steel_textures import ASSETS, contexts, read_png, write_png

FAMILY = ASSETS / "textures/block/galvanized_steel"
OUTPUT = FAMILY / "smooth"
SIZE = 32
LAST = SIZE - 1
EMPTY_CONTEXT = (False,) * 8


def connected_tile(base, reference, context):
    up, down, left, right, tl, tr, bl, br = context
    tile = [row.copy() for row in base]

    # The bolted block uses a one-pixel highlight on the top and left and
    # a one-pixel shadow on the bottom and right.
    for y in range(SIZE):
        if not left:
            tile[y][0] = reference[SIZE // 2][0]
        if not right:
            tile[y][LAST] = reference[SIZE // 2][LAST]
    for x in range(SIZE):
        if not down and (x != 0 or left):
            tile[LAST][x] = reference[LAST][SIZE // 2]
        if not up:
            tile[0][x] = reference[0][SIZE // 2]

    # Retain one corner pixel where the perpendicular neighbours join
    # but their shared diagonal is exposed.
    for x, y, joined, diagonal in (
        (0, 0, up and left, tl),
        (LAST, 0, up and right, tr),
        (0, LAST, down and left, bl),
        (LAST, LAST, down and right, br),
    ):
        if joined and not diagonal:
            tile[y][x] = reference[y][x]
    return tile


def generate():
    reference = read_png(FAMILY / "galvanized_steel_block.png")
    mapping = contexts()
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for suffix in ("", "_90", "_180", "_270"):
        base = read_png(FAMILY / f"galvanized_steel_base{suffix}.png")
        assert len(base) == len(base[0]) == SIZE
        isolated = connected_tile(base, reference, EMPTY_CONTEXT)
        name = f"smooth_galvanized_steel_block{suffix}"
        write_png(OUTPUT / f"{name}.png", isolated)

        tiles = [connected_tile(base, reference, mapping[index]) if index in mapping else isolated
                 for index in range(64)]
        atlas = [
            [pixel for tile in tiles[row:row + 8] for pixel in tile[y]]
            for row in range(0, 64, 8)
            for y in range(SIZE)
        ]
        write_png(OUTPUT / f"{name}_connected.png", atlas)


if __name__ == "__main__":
    generate()
