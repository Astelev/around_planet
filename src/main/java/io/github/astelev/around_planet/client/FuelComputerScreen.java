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
  private EditBox temperature, requested;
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
    var oldRequested =
        requested == null
            ? String.format(Locale.ROOT, "%.1f", be.requestedDeltaV())
            : requested.getValue();
    int fieldWidth = (panelWidth - 36) / 2;
    requested =
        addRenderableWidget(
            new EditBox(
                font,
                left + 12,
                top + panelHeight - 70,
                fieldWidth,
                20,
                Component.translatable("around_planet.fuel_computer.requested")));
    requested.setMaxLength(12);
    requested.setValue(oldRequested);
    temperature =
        addRenderableWidget(
            new EditBox(
                font,
                left + 24 + fieldWidth,
                top + panelHeight - 70,
                fieldWidth,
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
                    double goal = Double.parseDouble(requested.getValue());
                    if (Double.isFinite(value)
                        && value >= 23
                        && value <= 100000
                        && Double.isFinite(goal)
                        && goal >= 0
                        && goal <= 10000000) {
                      if (minecraft.getConnection() != null
                          && minecraft.getConnection().hasChannel(FuelComputerPayload.Plan.TYPE))
                        PacketDistributor.sendToServer(
                            new FuelComputerPayload.Plan(be.getBlockPos(), value, goal));
                      else
                        PacketDistributor.sendToServer(
                            new FuelComputerPayload(be.getBlockPos(), value));
                    }
                  } catch (NumberFormatException ignored) {
                  }
                })
            .bounds(left + 12, top + panelHeight - 26, fieldWidth, 18)
            .build());
    addRenderableWidget(
        Button.builder(Component.literal("?"), b -> {})
            .bounds(left + panelWidth - 24, top + 5, 16, 16)
            .tooltip(
                Tooltip.create(Component.translatable("around_planet.fuel_computer.assumptions")))
            .build());
    addRenderableWidget(
        Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(left + 24 + fieldWidth, top + panelHeight - 26, fieldWidth, 18)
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
          number(report.getDouble("FuelMass")),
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
    if (status.equals("ready") && report.contains("RequestedReachable")) {
      if (report.getBoolean("RequestedReachable")) {
        line(
            g,
            111,
            "requested_time",
            number(report.getDouble("RequestedDeltaV")),
            number(report.getDouble("RequestedBurnSeconds")));
        line(
            g,
            126,
            "requested_fuel",
            number(report.getDouble("RequestedBurnedMass")),
            number(report.getDouble("RequestedEndMass")));
      } else {
        g.drawWordWrap(
            font,
            Component.translatable(
                "around_planet.fuel_computer.unreachable",
                number(report.getDouble("RequestedDeltaV"))),
            left + 12,
            top + 111,
            panelWidth - 24,
            0xFFD58C);
      }
    }
    if (panelHeight >= 250) line(g, 151, "links", be.linkCount());
    line(g, panelHeight - 85, "requested");
    g.drawString(
        font,
        Component.translatable("around_planet.fuel_computer.temperature_short"),
        left + 24 + (panelWidth - 36) / 2,
        top + panelHeight - 85,
        0xC4D8DD);
    line(g, panelHeight - 44, "temperature_used", number(be.temperature()));
    super.render(g, mx, my, dt);
  }
}
