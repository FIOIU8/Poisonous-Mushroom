package io.github.poisonousmushroom.client;

import java.util.random.RandomGenerator;
import net.minecraft.world.entity.player.Input;

/** Each newly pressed movement key gets a direction, which it keeps until released. */
final class HallucinationMovement {
    private final int[] directions = {-1, -1, -1, -1};
    private final RandomGenerator random;

    HallucinationMovement(RandomGenerator random) {
        this.random = random;
    }

    Input remap(Input input, boolean sprintLocked) {
        int pressed = (input.forward() ? 1 : 0) | (input.backward() ? 2 : 0)
            | (input.left() ? 4 : 0) | (input.right() ? 8 : 0);
        int used = 0;
        for (int i = 0; i < directions.length; i++) {
            if ((pressed & (1 << i)) == 0) directions[i] = -1;
            if (directions[i] >= 0) used |= 1 << directions[i];
        }

        for (int i = 0; i < directions.length; i++) {
            if ((pressed & (1 << i)) == 0 || directions[i] >= 0) continue;
            int choices = 15 & ~used;
            // With one direction held, let a second press produce a diagonal instead of cancelling it.
            if (Integer.bitCount(used) == 1) choices &= ~(1 << (Integer.numberOfTrailingZeros(used) ^ 1));
            int pick = random.nextInt(Integer.bitCount(choices));
            while (pick-- > 0) choices &= choices - 1;
            directions[i] = Integer.numberOfTrailingZeros(choices);
            used |= 1 << directions[i];
        }
        return new Input((used & 1) != 0, (used & 2) != 0, (used & 4) != 0, (used & 8) != 0,
            input.jump(), input.shift(), input.sprint() && !sprintLocked);
    }

    void reset() {
        java.util.Arrays.fill(directions, -1);
    }
}
