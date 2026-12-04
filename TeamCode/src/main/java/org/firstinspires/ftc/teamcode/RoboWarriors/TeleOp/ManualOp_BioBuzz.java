package org.firstinspires.ftc.teamcode.RoboWarriors.TeleOp;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.Console;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.biobuzzConfigurer;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.configBuilder;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.bot;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.seasonConfigurer;

import java.util.Locale;
import java.io.File;

@TeleOp(name="ManualOP", group="BioBuzz")
public class ManualOp_BioBuzz extends OpMode {
    private Console console;
    bot robot = new bot();
    Telemetry tm;
    configBuilder config = new configBuilder();
    seasonConfigurer season = new biobuzzConfigurer(); // BioBuzz season

    // RUNTIME VARIABLES
    boolean debugMode;
    final double fb_fix = -1;

    // PUBLICITY VARIABLES
    double fb, rt, cw;
    boolean intake = false, outtake = false;
    boolean debug;
    int intakerange, outtakerange;
    public boolean waiting;
    public ElapsedTime actionTimer = new ElapsedTime();

    @Override
    public void init() {
        tm = telemetry;
        tm.setDisplayFormat(Telemetry.DisplayFormat.HTML);
        console = new Console(tm);

        File file = new File(AppUtil.FIRST_FOLDER, "Robo Warriors/biobuzz31767.jsonc");

        config.init(file, hardwareMap, season);

        if (config.hasErrors()) { for (String key : config.errors) {console.error("Config", key, true);} tm.update(); return; }
        if (config.hasWarnings()) { for (String key : config.warnings) {console.warn("Config", key, true);} tm.update(); }

        robot.init(config);

        debugMode = true;
    }

    @Override
    public void loop() {
        if (!config.config.controls.invert) { // If (false)
            fb = (fb_fix * gamepad1.left_stick_y); //forwards backwards; gamepad returns backwards
            rt = gamepad1.right_stick_x; //rotate
            cw = gamepad1.left_stick_x; //crabwalk
        } else {
            fb = (fb_fix * gamepad1.right_stick_y); //forwards backwards; gamepad returns backwards
            rt = gamepad1.left_stick_x; //rotate
            cw = gamepad1.right_stick_x; //crabwalk
        }

        if (Math.abs(fb) < config.config.controls.deadZone) fb = 0;
        if (Math.abs(rt) < config.config.controls.deadZone) rt = 0;
        if (Math.abs(cw) < config.config.controls.deadZone) cw = 0;

        if (config.hasMotor("intake")) {
            if (gamepad2.leftBumperWasReleased()) {
                intake = !intake;
            }

            if (intake) {
                robot.teleop.take("in", config.config.motorPowers.intake.get(intakerange));
            } else {
                robot.teleop.take("in", 0);
            }

            if (gamepad2.leftTriggerWasPressed()) {
                intakerange = (intakerange + 1) % config.config.motorPowers.intake.size();
            }
        }

        if (config.hasMotor("outtake")) {
            if (gamepad2.rightBumperWasReleased()) {
                outtake = !outtake;
            }

            if (outtake) {
                robot.teleop.take("lm", config.config.motorPowers.launchingMotor.get(0));
                robot.teleop.take("out", config.config.motorPowers.outtake.get(outtakerange));
            } else {
                robot.teleop.take("out", 0);
                robot.teleop.take("lm", 0);
            }

            if (gamepad2.rightTriggerWasPressed()) {
                outtakerange = (outtakerange + 1) % config.config.motorPowers.outtake.size();
            }
        }

        // Servo stuff; Higher is more up; 180 is the lowest you should use
        if (gamepad2.cross) {
            robot.teleop.servo("svt", 250);
        } else {
            robot.teleop.servo("svt", 180);
        }

        // Not working; Supposed to rotate robot a bit for about a second, then go back
        if (gamepad2.squareWasReleased()) {
            robot.teleop.drive(0, -0.5, 0);
            waiting = true;
        }

        if (waiting && actionTimer.milliseconds() >= 1000) {
            robot.teleop.drive(0, 0.5, 0);
            waiting = false;
            actionTimer.reset();
        }

        if ((gamepad2.dpadRightWasReleased() || gamepad1.dpadRightWasReleased()) && debugMode) debug = !debug;
        if (debug) debug();

        robot.teleop.drive(fb, rt, cw);
    }

    public void debug() {
        console.h1("Debug Menu", "#DDD");
        console.info("In?" + intake);
        console.info("Out?" + outtake);
        console.info("Waiting?" + waiting);
        console.info("Intake-range:" + intakerange + "Intake power:" + config.config.motorPowers.intake.get(intakerange));
        console.info("Outtake-range:" + outtakerange + "Intake power:" + config.config.motorPowers.outtake.get(outtakerange));
        console.log(String.format(Locale.ENGLISH, "Movement Values FB: %.2f | RT: %.2f | CW: %.2f", fb, rt, cw)); // Forwards|Backwards Rotate Crabwalk
        console.info("Servo Position", String.format(Locale.ENGLISH, "%.4f", robot.teleop.servoPos(robot.svt)));
    }
}