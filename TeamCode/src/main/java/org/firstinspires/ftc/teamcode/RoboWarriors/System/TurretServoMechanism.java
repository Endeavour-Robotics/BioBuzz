package org.firstinspires.ftc.teamcode.RoboWarriors.System;

/*
 * TurretServoMechanism: a CONTINUOUS ROTATION servo (CRServo) version of Brogan M. Pratt's
 * TurretMechanismTutorial, written by Claude for Sean (Robo Warriors). Brogan's motor files
 * are NOT changed; this is a new class with the same methods (init, setkP/getkP,
 * setkD/getkD, resetTimer, update) so his OpMode pattern still works.
 * Lives in RoboWarriors/System with the team's other robot classes.
 *
 * A CR servo takes a power (-1 to 1) like a motor, so this is Brogan's PD on the tag's
 * bearing, sending power to the CR servo instead of the motor:
 *  - inside ANGLE_TOLERANCE degrees it stops (deadband)
 *  - outside it, power is at least MIN_POWER (to get past friction) and at most MAX_POWER
 *  - no tag, or the newest camera frame is older than STALE_FRAME_SEC: it stops
 *
 * NO POSITION LIMITS: a CR servo can't tell where it is, so nothing here stops the turret
 * from winding past its wires or hard stops. Watch it the first time, and keep MAX_POWER low.
 *
 * Untested on hardware. Set the constants below on the robot.
 */

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;

public class TurretServoMechanism {

    // ---------------- settings to check on the robot ----------------
    // Name of the CR servo in the Control Hub configuration, used when the team's
    // biobuzz31767.jsonc has no "servoConfig": { "turret": ["..."] } entry.
    // Capitalized like the team's other device names (FrontLeft, Intake, Outtake).
    // In the Control Hub config, set this port's type to "Continuous Rotation Servo".
    public static String SERVO_NAME = "Turret";
    // Flip this if the turret turns AWAY from the tag.
    public static boolean REVERSED = false;

    // Fastest the turret may turn (0 to 1). Start low: there are no position limits.
    public static double MAX_POWER = 0.5;
    // Smallest power that actually moves the turret. Raise it if the turret hums but
    // doesn't move near the target; lower it if it buzzes back and forth.
    public static double MIN_POWER = 0.06;
    // Inside this many degrees of the tag's center, the turret stops.
    public static double ANGLE_TOLERANCE = 1.0;
    // Stop if the newest camera frame is older than this (camera froze or lagged).
    public static double STALE_FRAME_SEC = 0.25;
    // -----------------------------------------------------------------

    private CRServo turret;

    private double kP = 0.02;
    private double kD = 0.0;
    private double goalX = 0;
    private double lastError = 0;
    private boolean hadTarget = false;
    private double power = 0;
    private double errorShown = 0;
    private long lastFrameTime = -1;

    private final ElapsedTime timer = new ElapsedTime();       // time between camera frames (D term)
    private final ElapsedTime frameTimer = new ElapsedTime();  // age of the newest frame

    public void init(HardwareMap hwMap) {
        init(hwMap, SERVO_NAME);
    }

    /** @param servoName the turret CR servo's name in the Control Hub configuration */
    public void init(HardwareMap hwMap, String servoName) {
        turret = hwMap.get(CRServo.class, servoName);
        turret.setDirection(REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        turret.setPower(0);
    }

    public void setkP(double newKP) {
        kP = newKP;
    }

    public double getkP() {
        return kP;
    }

    public void setkD(double newKD) {
        kD = newKD;
    }

    public double getkD() {
        return kD;
    }

    /** Power being sent to the CR servo (-1 to 1). */
    public double getPower() {
        return power;
    }

    /** Last bearing error to the tag, in degrees (0 = centered). */
    public double getError() {
        return errorShown;
    }

    public void resetTimer() {
        timer.reset();
        frameTimer.reset();
    }

    public void stop() {
        power = 0;
        turret.setPower(0);
        hadTarget = false;
        lastError = 0;
    }

    public void update(AprilTagDetection curID) {
        if (curID == null || curID.ftcPose == null) {
            stop();
            return;
        }

        if (curID.frameAcquisitionNanoTime == lastFrameTime) {
            // Same camera frame as last loop: keep the power set for it,
            // unless the camera has stopped sending new frames.
            if (frameTimer.seconds() > STALE_FRAME_SEC) stop();
            return;
        }
        lastFrameTime = curID.frameAcquisitionNanoTime;
        frameTimer.reset();

        double deltaTime = timer.seconds();
        timer.reset();

        // -------- PD on the bearing (same error as Brogan's) --------
        double error = goalX - curID.ftcPose.bearing;
        errorShown = error;

        double dTerm = 0;
        if (hadTarget && deltaTime > 0) {
            dTerm = ((error - lastError) / deltaTime) * kD;
        }
        lastError = error;
        hadTarget = true;

        if (Math.abs(error) < ANGLE_TOLERANCE) {
            power = 0;
        } else {
            power = error * kP + dTerm;
            // at least MIN_POWER so it doesn't stall just short of the target
            if (Math.abs(power) < MIN_POWER) power = Math.copySign(MIN_POWER, error);
            power = Range.clip(power, -MAX_POWER, MAX_POWER);
        }

        turret.setPower(power);
    }
}
