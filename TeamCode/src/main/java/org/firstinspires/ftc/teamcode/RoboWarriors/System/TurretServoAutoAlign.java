package org.firstinspires.ftc.teamcode.RoboWarriors.System;

/*
 * TurretServoAutoAlign: Brogan M. Pratt's TurretAutoAlignOpModeTutorial, redone by Claude for
 * Sean so it runs a CONTINUOUS ROTATION servo turret on this repo (FTC SDK 12.0, BIOBUZZ).
 * Brogan's files are not changed. The turret follows the tag on its own the whole time the
 * OpMode runs; no button is needed.
 *
 * Changes from Brogan's OpMode:
 *  - TurretServoMechanism (CR servo, power) instead of TurretMechanismTutorial (motor)
 *  - TurretTagCamera instead of AprilTagWebcam, and it aims at your alliance's BIOBUZZ
 *    SCORING cluster instead of DECODE tag 20 (gamepad1 Y swaps red/blue)
 *  - the turret servo's name comes from the team config file, same file ManualOP reads:
 *    sd:/FIRST/Robo Warriors/biobuzz31767.jsonc -> "servoConfig": { "turret": ["Turret"] }
 *    If that entry isn't there, it uses TurretServoMechanism.SERVO_NAME ("Turret").
 *  - starting tuning step is 0.001 (kP starts at 0.02)
 * Live tuning is Brogan's: gamepad1 D-pad L/R = P, U/D = D, B = step size.
 * Untested on hardware.
 */
// comment to push
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.TurretServoMechanism;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.TurretTagCamera;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.biobuzzConfigurer;
import org.firstinspires.ftc.teamcode.RoboWarriors.System.configBuilder;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

import java.io.File;
import java.util.List;

@TeleOp(name = "Turret Auto Align (Servo)", group = "BioBuzz")
public class TurretServoAutoAlign extends OpMode {
    // BIOBUZZ cluster names from the SDK's tag library.
    static final String BLUE_TARGET = "BLUE SCORING"; // tags 42-45
    static final String RED_TARGET = "RED SCORING";   // tags 30-33
    boolean blueAlliance = true;

    private final TurretTagCamera camera = new TurretTagCamera();
    private final TurretServoMechanism turret = new TurretServoMechanism();
    private final configBuilder config = new configBuilder();
    private String servoName = TurretServoMechanism.SERVO_NAME;


    // ---------------- used to auto update P and D ---------------------
    double[] stepSizes = {0.1, 0.01, 0.001, 0.0001, 0.00001, 0.000001, 0.0000001};
    // Index to select the current step size from the array.
    int stepIndex = 2;


    @Override
    public void init() {
        // Turret servo name from the team config, if it has one.
        File file = new File(AppUtil.FIRST_FOLDER, "Robo Warriors/biobuzz31767.jsonc");
        config.init(file, hardwareMap, new biobuzzConfigurer());
        if (config.config != null && config.config.hardware != null
                && config.config.hardware.servoConfig != null) {
            List<String> entry = config.config.hardware.servoConfig.get("turret");
            if (entry != null && !entry.isEmpty() && entry.get(0) != null && !entry.get(0).isEmpty()) {
                servoName = entry.get(0);
            }
        }

        camera.init(hardwareMap);
        turret.init(hardwareMap, servoName);
        telemetry.addLine("Initialized all mechanisms");
        telemetry.addData("Turret CR servo", servoName);
    }

    @Override
    public void init_loop() {
        camera.trySetExposure();
        if (gamepad1.yWasPressed()) blueAlliance = !blueAlliance;
        telemetry.addData("Alliance", "%s (Y to swap)", blueAlliance ? "BLUE" : "RED");
        telemetry.addData("Camera", camera.isExposureSet() ? "ready" : "waiting...");
        telemetry.addData("Turret CR servo", servoName);
    }

    @Override
    public void start() {
        turret.resetTimer();
    }

    @Override
    public void loop() {
        camera.trySetExposure();

        if (gamepad1.yWasPressed()) blueAlliance = !blueAlliance;
        String targetName = blueAlliance ? BLUE_TARGET : RED_TARGET;

        // vision logic
        camera.update();
        AprilTagDetection target = camera.getCluster(targetName);

        turret.update(target);

        // update P and D on the fly
        // 'B' button cycles through the different step sizes for tuning precision.
        if (gamepad1.bWasPressed()) {
            stepIndex = (stepIndex + 1) % stepSizes.length; // Modulo wraps the index back to 0.
        }

        // D-pad left/right adjusts the P gain.
        if (gamepad1.dpadLeftWasPressed()) {
            turret.setkP(turret.getkP() - stepSizes[stepIndex]);
        }
        if (gamepad1.dpadRightWasPressed()) {
            turret.setkP(turret.getkP() + stepSizes[stepIndex]);
        }

        // D-pad up/down adjusts the D gain.
        if (gamepad1.dpadUpWasPressed()) {
            turret.setkD(turret.getkD() + stepSizes[stepIndex]);
        }
        if (gamepad1.dpadDownWasPressed()) {
            turret.setkD(turret.getkD() - stepSizes[stepIndex]);
        }

        telemetry.addData("Target", "%s (Y to swap)", targetName);
        if (target != null) {
            telemetry.addData("Seen", camera.describe(target));
        } else {
            telemetry.addData("Seen", "No %s cluster. Turret stopped (%d detections)",
                    targetName, camera.count());
        }
        telemetry.addLine("-----------------------------");
        telemetry.addData("Turret power", "%.2f", turret.getPower());
        telemetry.addData("Aim error", "%.1f deg", turret.getError());
        telemetry.addData("Tuning P", "%.7f (D-Pad L/R)", turret.getkP());
        telemetry.addData("Tuning D", "%.7f (D-Pad U/D)", turret.getkD());
        telemetry.addData("Step Size", "%.7f (B Button)", stepSizes[stepIndex]);

    }

    @Override
    public void stop() {
        turret.stop();
        camera.stop();
    }
}