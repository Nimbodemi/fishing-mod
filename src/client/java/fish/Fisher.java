package flip;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;

public class Fisher implements ClientModInitializer {
    private boolean held;      // right click was down last tick
    private boolean ourUse;    // true while the mod itself uses the rod
    private int recastIn;      // ticks until recast, 0 = nothing pending

    @Override
    public void onInitializeClient() {
        // stop vanilla's held-click repeat from reeling and casting over and over
        UseItemCallback.EVENT.register((player, level, hand) -> {
            boolean repeat = held && !ourUse && level.isClientSide()
                    && allowed(Minecraft.getInstance())
                    && player.getItemInHand(hand).is(Items.FISHING_ROD);
            return repeat ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    // your friend's server address, exactly as typed in the server list
    private static final String FRIEND_SERVER = "change.me.example";

    // single-player or your friend's server only; never Hypixel
    private static boolean allowed(Minecraft client) {
        if (client.hasSingleplayerServer()) return true;
        var server = client.getCurrentServer();
        if (server == null) return false;
        String ip = server.ip.trim().toLowerCase();
        return ip.equals(FRIEND_SERVER.toLowerCase());
    }

    private void tick(Minecraft client) {
        held = client.options.keyUse.isDown();
        var player = client.player;
        if (!held || player == null || !allowed(client)
                || !player.getMainHandItem().is(Items.FISHING_ROD)) {
            recastIn = 0;
            return;
        }
        if (recastIn > 0) {
            if (--recastIn == 0 && player.fishing == null) use(client);
        } else if (player.fishing != null && biting(player.fishing)) {
            use(client);    // reel
            recastIn = 12;  // recast 0.6 s later
        }
    }

    private void use(Minecraft client) {
        ourUse = true;
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        client.player.swing(InteractionHand.MAIN_HAND);
        ourUse = false;
    }

    private static boolean biting(Object hook) {
        try {
            Field f = hook.getClass().getDeclaredField("biting");
            f.setAccessible(true);
            return f.getBoolean(hook);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
