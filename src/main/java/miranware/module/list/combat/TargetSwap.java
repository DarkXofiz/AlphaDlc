package miranware.module.list.combat;

import com.google.common.eventbus.Subscribe;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import miranware.event.list.EventAttack;
import miranware.event.list.EventTick;
import miranware.module.Module;
import miranware.module.ModuleCategory;
import miranware.module.ModuleInformation;
import miranware.module.settings.BooleanSetting;
import miranware.module.settings.SliderSetting;
import miranware.util.base.Instance;
import miranware.util.player.other.InventoryUtil;
import miranware.util.text.ValueUnit;

@ModuleInformation(
   moduleName = "TargetSwap",
   moduleDesc = "Holds the firework slot while targeting and swaps to the sword on hit",
   moduleCategory = ModuleCategory.COMBAT
)
public class TargetSwap extends Module {
   private final BooleanSetting onlyGliding = new BooleanSetting("Only While Gliding", true);
   private final SliderSetting swordSlot = new SliderSetting(
      "Sword Slot", ValueUnit.countable("slot", "slots", "slots"), 1.0, 1.0, 9.0, 1.0
   );
   private final BooleanSetting returnToFirework = new BooleanSetting("Return To Fireworks", true);
   private final SliderSetting returnDelay = new SliderSetting(
      "Return Delay", ValueUnit.countable("tick", "ticks", "ticks"), 5.0, 0.0, 20.0, 1.0
   ).setVisible(() -> this.returnToFirework.getValue());
   private LivingEntity lastTarget;
   private boolean hitDone;
   private int holdTicks;

   @Override
   public void onEnable() {
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.reset();
      super.onDisable();
   }

   @Subscribe
   private void onTick(EventTick ignored) {
      KillAura aura = this.getActiveAura();
      if (aura == null) {
         this.reset();
         return;
      }

      LivingEntity target = aura.getTarget();
      if (target == null) {
         this.reset();
         return;
      }

      if (target != this.lastTarget) {
         this.lastTarget = target;
         this.hitDone = false;
         this.holdTicks = 0;
      }

      if (this.holdTicks > 0) {
         this.holdTicks--;
         return;
      }

      if (this.hitDone && !this.returnToFirework.getValue()) {
         return;
      }

      this.selectFireworkSlot();
   }

   @Subscribe
   private void onAttack(EventAttack e) {
      if (e.isCancelled()) {
         return;
      }

      KillAura aura = this.getActiveAura();
      if (aura == null) {
         return;
      }

      LivingEntity target = aura.getTarget();
      if (target == null || e.getEntity() != target) {
         return;
      }

      this.selectSlot(this.swordSlot.getIntValue() - 1);
      this.lastTarget = target;
      this.hitDone = true;
      this.holdTicks = this.returnToFirework.getValue() ? this.returnDelay.getIntValue() : 0;
   }

   private KillAura getActiveAura() {
      if (this.mc.player == null || this.mc.world == null || this.mc.interactionManager == null) {
         return null;
      }

      if (this.onlyGliding.getValue() && !this.mc.player.isGliding()) {
         return null;
      }

      KillAura aura = Instance.get(KillAura.class);
      return aura != null && aura.isEnabled() ? aura : null;
   }

   private void selectFireworkSlot() {
      int slot = InventoryUtil.searchItemHotbar(Items.FIREWORK_ROCKET);
      if (slot != -1) {
         this.selectSlot(slot);
      }
   }

   private void selectSlot(int slot) {
      if (slot >= 0 && slot <= 8 && this.mc.player != null) {
         PlayerInventory inventory = this.mc.player.getInventory();
         if (inventory.selectedSlot != slot) {
            inventory.selectedSlot = slot;
         }
      }
   }

   private void reset() {
      this.lastTarget = null;
      this.hitDone = false;
      this.holdTicks = 0;
   }
}
