package com.charlietaff.mytalkingtaff.dash

/**
 * Hand-crafted levels, written as a sequence of patterns. The cursor moves right as patterns are
 * added; each pattern leaves the landing room the physics needs. The test solver proves they are
 * beatable even with input only every fourth frame.
 */
private class LB(private val baseSpeed: Float) {
    var cx = 12f // a run-up before the first hazard
    val gaps = ArrayList<Gap>()
    val blocks = ArrayList<Block>()
    val spikes = ArrayList<Spike>()
    val orbs = ArrayList<Orb>()
    val coins = ArrayList<Coin>()
    val speedPortals = ArrayList<SpeedPortal>()
    val modePortals = ArrayList<ModePortal>()
    val movers = ArrayList<Mover>()
    val ceilings = ArrayList<Gap>()
    private var shipStart = -1f

    fun run(n: Float) = apply { cx += n }
    fun spike(n: Int) = apply { repeat(n) { spikes.add(Spike(cx, 0f)); cx += 1f } }
    fun gap(n: Float) = apply { gaps.add(Gap(cx, cx + n)); cx += n }
    fun block(h: Float, w: Float = 1f) = apply { blocks.add(Block(cx, 0f, w, h)); cx += w }
    fun float(y: Float, w: Float) = apply { blocks.add(Block(cx, y, w, 0.5f)); cx += w }
    fun orb(y: Float) = apply { orbs.add(Orb(cx, y)) }
    fun coin(y: Float) = apply { coins.add(Coin(cx, y)) }
    fun speed(m: Float) = apply { speedPortals.add(SpeedPortal(cx, m)); cx += 1f }
    /** A pit with a bobbing platform in it: jump on, ride, jump off. */
    fun moverGap(total: Float, offset: Float, w: Float, amp: Float, period: Float, phase: Float = 0f) = apply {
        gaps.add(Gap(cx, cx + total))
        movers.add(Mover(cx + offset, 0f, w, amp, period, phase))
        cx += total
    }
    fun mover(w: Float, y0: Float, amp: Float, period: Float, phase: Float = 0f) = apply { movers.add(Mover(cx, y0, w, amp, period, phase)); cx += w }

    fun shipStart() = apply { modePortals.add(ModePortal(cx, DashMode.SHIP)); cx += 1f; shipStart = cx }
    fun shipEnd() = apply { modePortals.add(ModePortal(cx, DashMode.CUBE)); ceilings.add(Gap(shipStart, cx)); cx += 1f }
    /** A pillar rising from the floor in a ship corridor. */
    fun rise(h: Float, w: Float = 1.5f) = apply { blocks.add(Block(cx, 0f, w, h)); cx += w }
    /** A block hanging from the ceiling in a ship corridor. */
    fun hang(h: Float, w: Float = 1.5f) = apply { blocks.add(Block(cx, DashEngine.CEIL - h, w, h)); cx += w }

    fun build(id: Int, name: String, blurb: String, theme: DashTheme, bpm: Int): DashLevel {
        cx += 10f
        return DashLevel(
            id, name, blurb, theme, bpm, baseSpeed, cx, gaps, blocks, spikes.sortedBy { it.x },
            orbs, coins, speedPortals.sortedBy { it.x }, modePortals.sortedBy { it.x }, movers, ceilings,
        )
    }
}

object DashLevels {
    val all: List<DashLevel> by lazy { listOf(level1(), level2(), level3(), level4(), level5()) }
    fun byId(id: Int) = all.first { it.id == id }

    // 1: easy, clean sightlines.
    private fun level1(): DashLevel {
        val b = LB(8.5f)
        b.coin(1.2f).run(8f)
        b.spike(1).run(7f).coin(2.5f)
        b.spike(1).run(7f)
        b.spike(2).run(7f).coin(1.2f)
        b.block(1f).run(7f)
        b.gap(2f).run(7f)
        b.spike(1).run(6f).spike(1).run(7f).coin(2.4f)
        b.block(1f, 2f).run(7f)
        b.gap(3f).run(7f)
        b.spike(3).run(8f).coin(2.8f)
        b.block(1f).run(5f).block(1f).run(7f)
        b.spike(2).run(6f).spike(2).run(7f).coin(1.2f)
        b.gap(3f).run(6f).spike(1).run(8f)
        return b.build(
            1, "Filbert Way Warmup", "Easy rhythm hops. Learn the beat.",
            DashTheme(0xFF0B3BAA, 0xFF6FA0FF, 0xFF1B5E20, 0xFF66BB6A, 0xFF2E6BFF, 0xFFFFC72C, 0xFFFFFFFF, "stadium"), 120,
        )
    }

    // 2: faster, tight clusters, rapid hop chains.
    private fun level2(): DashLevel {
        val b = LB(10f)
        b.run(2f).spike(1).run(6.5f).spike(1).run(6.5f).spike(1).run(6.5f).coin(2.6f).spike(2).run(7f)
        b.block(1f).run(6f).block(1f, 2f).run(7f)
        b.spike(1).run(5.5f).spike(1).run(5.5f).spike(1).run(5.5f).spike(1).run(7f).coin(1.2f)
        b.gap(3f).run(6f).gap(3f).run(6f).spike(1).run(7f)
        b.spike(3).run(7f).block(1f).run(5.5f).spike(2).run(7.5f).coin(2.8f)
        b.float(1.5f, 3f).run(3f).spike(1).run(7f)
        b.gap(4f).run(7f).spike(2).run(5.5f).spike(2).run(7f)
        b.spike(1).run(5f).spike(1).run(5f).spike(1).run(5f).spike(1).run(5f).spike(1).run(8f).coin(1.2f)
        return b.build(
            2, "King Power Counter-Attack", "Fast breaks and Vardy hop chains.",
            DashTheme(0xFF1E3E9E, 0xFFFF9E57, 0xFF263238, 0xFFFFC72C, 0xFF3F51B5, 0xFFFFFFFF, 0xFFFFFFFF, "dusk"), 140,
        )
    }

    // 3: nmap grid, ship corridor with laser gaps.
    private fun level3(): DashLevel {
        val b = LB(10.5f)
        b.run(2f).spike(2).run(7f).coin(1.2f).block(1f).run(6.5f).spike(1).run(6.5f).spike(1).run(7f)
        b.gap(3f).run(6.5f).spike(2).run(6f).orb(1.6f).run(1f).spike(3).run(7f).coin(2.6f)
        b.block(1f).run(5.5f).block(2f, 1f).run(8f)
        b.shipStart().run(6f)
        b.rise(2.5f).run(7f).hang(2.5f).run(7f).rise(3f).run(7f).hang(3f).run(7f).coin(3.6f).rise(2.5f).run(7f).hang(2.5f).run(7f)
        b.rise(3.5f).run(7f).hang(3.5f).run(6f)
        b.shipEnd().run(6f)
        b.spike(1).run(6f).spike(1).run(6f).spike(2).run(7f).gap(3f).run(7f).spike(1).run(8f).coin(1.2f)
        return b.build(
            3, "nmap Grid & Laser Gaps", "Scan the grid. Fly the laser gaps.",
            DashTheme(0xFF02110A, 0xFF0B3D24, 0xFF031A0E, 0xFF00FF88, 0xFF0A3D22, 0xFF00FF88, 0xFFB9FFD9, "grid"), 150,
        )
    }

    // 4: cinema, film-strip hazards, moving platforms, a speed portal.
    private fun level4(): DashLevel {
        val b = LB(10.5f)
        b.run(2f).spike(2).run(6.5f).block(1f).run(6f).spike(1).run(6f).spike(2).run(7f).coin(2.6f)
        b.moverGap(7f, 1.5f, 3f, 0.5f, 2.4f).run(6.5f).spike(1).run(7f)
        b.speed(1.2f).run(5f).spike(1).run(7f).spike(1).run(7f).spike(2).run(7.5f).coin(1.2f)
        b.orb(1.8f).run(1f).spike(3).run(8f).block(1.5f).run(6.5f).spike(2).run(7f)
        b.moverGap(8f, 2f, 3.5f, 0.6f, 2.8f, 1.5f).run(6f).spike(2).run(6f).spike(1).run(7f).coin(2.8f)
        b.block(1f).run(5f).block(1f).run(5f).block(1f).run(7.5f).spike(1).run(7f).gap(4f).run(7f)
        b.speed(1f).run(5f).spike(2).run(7f)
        return b.build(
            4, "35mm Reel Rush", "Film strips, sprockets and a camera that pulses.",
            DashTheme(0xFF12081F, 0xFF3A1C5C, 0xFF2A0D3D, 0xFFFFD54F, 0xFF6A1B9A, 0xFFFFD54F, 0xFFFFE082, "reel"), 160,
        )
    }

    // 5: root overclock: fast, dense, punishing.
    private fun level5(): DashLevel {
        val b = LB(12.5f)
        b.run(2f).spike(2).run(7.5f).spike(1).run(7f).spike(3).run(8f).coin(1.2f)
        b.block(1f).run(6f).block(1f, 2f).run(6f).spike(2).run(8f)
        b.gap(4f).run(6.5f).spike(2).run(6.5f).gap(3f).run(7.5f).coin(2.8f)
        b.orb(1.8f).run(1f).spike(3).run(7f).orb(1.8f).run(1f).spike(3).run(8f)
        b.shipStart().run(5f)
        b.rise(3f, 1.5f).run(6f).hang(3f, 1.5f).run(6f).rise(3.5f, 1.5f).run(6f).hang(3.5f, 1.5f).run(6f).rise(3f, 1.5f).run(6f).hang(3f, 1.5f).run(6f)
        b.shipEnd().run(7f)
        b.spike(1).run(6f).spike(1).run(6f).spike(1).run(6f).spike(2).run(8f).coin(1.2f)
        b.speed(1.15f).run(5f).spike(2).run(7.5f).gap(4f).run(8f).spike(3).run(8f).block(1f).run(7f).spike(2).run(8f)
        return b.build(
            5, "Root Overclock", "Demon gauntlet. sudo run --fast.",
            DashTheme(0xFF1A0000, 0xFF5A0A0A, 0xFF220505, 0xFFFF1744, 0xFF7F1010, 0xFFFF5252, 0xFFFFCDD2, "root"), 175,
        )
    }
}
