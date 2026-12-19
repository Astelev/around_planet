package io.github.astelev.around_planet.client;

import io.github.astelev.around_planet.fuelcomputer.*;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class FuelComputerScreen extends Screen {
  private final FuelComputerBlockEntity be;
  private EditBox temperature;
  private int left, top, panelWidth, panelHeight;

  public FuelComputerScreen(FuelComputerBlockEntity be) {
    super(be.getBlockState().getBlock().getName());
    this.be = be;
  }

  public static void open(FuelComputerBlockEntity be) {
    Minecraft.getInstance().setScreen(new FuelComputerScreen(be));
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void renderBackground(GuiGraphics g, int x, int y, float partial) {}

  @Override
  protected void init() {
    panelWidth = Math.min(380, width - 12);
    panelHeight = Math.min(274, height - 8);
    left = (width - panelWidth) / 2;
    top = (height - panelHeight) / 2;
    var old =
        temperature == null
            ? String.format(Locale.ROOT, "%.1f", be.temperature())
            : temperature.getValue();
    temperature =
        addRenderableWidget(
            new EditBox(
                font,
                left + 12,
                top + panelHeight - 70,
                panelWidth - 116,
                20,
                Component.translatable("around_planet.fuel_computer.temperature")));
    temperature.setMaxLength(12);
    temperature.setValue(old);
    addRenderableWidget(
        Button.builder(
                Component.translatable("around_planet.fuel_computer.calculate"),
                b -> {
                  try {
                    double value = Double.parseDouble(temperature.getValue());
                    if (Double.isFinite(value) && value >= 23 && value <= 100000)
                      PacketDistributor.sendToServer(
                          new FuelComputerPayload(be.getBlockPos(), value));
                  } catch (NumberFormatException ignored) {
                  }
                })
            .bounds(left + panelWidth - 98, top + panelHeight - 70, 86, 20)
            .build());
    addRenderableWidget(
        Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(left + 12, top + panelHeight - 26, panelWidth - 24, 18)
            .build());
  }

  @Override
  public void tick() {
    if (minecraft.level == null
        || be.isRemoved()
        || minecraft.level.getBlockEntity(be.getBlockPos()) != be) onClose();
  }

  private String number(double value) {
    return String.format(Locale.ROOT, "%,.1f", value);
  }

  private void line(GuiGraphics g, int y, String key, Object... values) {
    g.drawString(
        font,
        Component.translatable("around_planet.fuel_computer." + key, values),
        left + 12,
        top + y,
        0xC4D8DD);
  }

  @Override
  public void render(GuiGraphics g, int mx, int my, float dt) {
    g.fill(left, top, left + panelWidth, top + panelHeight, 0xF0182228);
    g.renderOutline(left, top, panelWidth, panelHeight, 0xFF597B83);
    g.drawCenteredString(font, title, left + panelWidth / 2, top + 9, 0xFFFFFF);
    var report = be.report;
    String status = report.getString("Status");
    if (status.equals("ready")) {
      g.drawCenteredString(
          font,
          "Δv  " + number(report.getDouble("DeltaV")) + " m/s",
          left + panelWidth / 2,
          top + 29,
          0x7DE8C1);
      line(
          g,
          47,
          "mass",
          number(report.getDouble("WetMass")),
          number(report.getDouble("FinalMass")));
      line(
          g,
          62,
          "fuel",
          number(report.getDouble("BurnedMass")),
          number(report.getDouble("FuelMass") - report.getDouble("BurnedMass")));
      line(
          g,
          77,
          "hydrolox",
          number(report.getDouble("Hydrogen") / 1000),
          number(report.getDouble("Oxygen") / 1000));
      line(
          g,
          92,
          "counts",
          report.getInt("Tanks"),
          report.getInt("Engines"),
          number(report.getDouble("BurnSeconds")));
    } else
      g.drawWordWrap(
          font,
          Component.translatable(
              "around_planet.fuel_computer.status." + (status.isEmpty() ? "waiting" : status)),
          left + 12,
          top + 31,
          panelWidth - 24,
          0xFFD58C);
    if (panelHeight >= 250) {
      g.drawWordWrap(
          font,
          Component.translatable("around_planet.fuel_computer.assumptions"),
          left + 12,
          top + 111,
          panelWidth - 24,
          0x8FA6AB);
      line(g, 153, "links", be.linkCount());
    }
    line(g, panelHeight - 85, "temperature");
    line(g, panelHeight - 44, "temperature_used", number(be.temperature()));
    super.render(g, mx, my, dt);
  }
}
