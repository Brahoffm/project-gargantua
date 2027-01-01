package com.daworld.nexus.compat;

import appeng.api.stacks.AEKey;
import com.daworld.nexus.Gas;
import com.daworld.nexus.Key;
import me.ramidzkh.mekae2.ae2.MekanismKey;

/** With Applied Mekanistics, AE2 knows gases too. Only loaded when that mod is there. */
final class AeGases {
    static AEKey to(Key k) { var s = Chemicals.theirs(Gas.id(k), 1); return s.isEmpty() ? null : MekanismKey.of(s); }
    static Key from(AEKey k) { return k instanceof MekanismKey m ? Gas.key(Chemicals.id(m.getStack())) : null; }
}
