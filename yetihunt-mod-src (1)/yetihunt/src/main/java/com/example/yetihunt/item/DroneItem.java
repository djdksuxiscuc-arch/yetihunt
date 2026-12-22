package com.example.yetihunt.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;
import com.example.yetihunt.entity.DroneEntity;

import javax.annotation.Nullable;
import java.util.List;

/** Дрон в инвентаре. Запускается пультом. В NBT хранится остаток заряда. */
public class DroneItem extends Item {
    public DroneItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int charge = stack.hasTag() && stack.getTag().contains("Charge")
                ? stack.getTag().getInt("Charge") : DroneEntity.CHARGE_MAX;
        int sec = Math.max(0, charge) / 20;
        tooltip.add(Component.translatable("tooltip.yetihunt.drone_charge",
                String.format("%d:%02d", sec / 60, sec % 60)).withStyle(ChatFormatting.GRAY));
    }
}
