package org.firstinspires.ftc.teamcode.RoboWarriors.TeleOp;

/*
 * TurretAutoTarget: the Tech Titans turret auto-aim on its own, so it can be dropped into any
 * TeleOp. Same logic as TechTitansTeleOp (Dec 4): the turret is a regular (position) servo,
 * the webcam is bolted to the FRAME, and the turret goes to the angle the camera sees the
 * alliance's basket tags at. When the tag leaves the camera's view, the Control Hub gyro keeps
 * it aimed. Untested in this split-out form.
 *
 * HOW TO USE IN YOUR TELEOP:
 *     TurretAutoTarget turret = new TurretAutoTarget();
 *     init():      turret.init(hardwareMap, telemetry);
 *     init_loop(): turret.setAlliance(true);   // true = RED, false = BLUE (pick before START)
 *     start():     turret.start();
 *     loop():      turret.update(gamepad2);     // auto-aim; gamepad 2 Y = manual, right stick turns it
 *                  (or turret.update(null) for auto-aim only)
 *     stop():      turret.stop();
 *
 * CONFIG NAMES: servo "Turret" (type: Servo, NOT continuous), webcam "Webcam 1", IMU "imu".
 *
 * SETUP NUMBERS (below):
 *   TURRET_POS_CENTER  servo position where the turret faces straight ahead. Find it with
 *                      gamepad 2 Y (manual) + right stick, read "pos" on the Driver Hub.
 *   TURRET_POS_SIGN    set to 1.0 if the turret swings AWAY from the tag.
 *   TURRET_DEG_PER_FULL_RANGE  degrees the turret turns from position 0 to 1. Lower = turns more.
 *   HUB_LOGO / HUB_USB how the Control Hub is mounted. Turn the robot LEFT by hand: "Robot
 *                      heading" must go UP.
 */

import android.util.Size;

import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.ExposureControl;
import org.firstinspires.ftc.robotcore.external.hardware.camera.controls.GainControl;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagGameDatabase;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import org.firstinspires.ftc.vision.apriltag.AprilTagSingleDetection;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class TurretAutoTarget {

    // ============================== NAMES ==============================
    static final String TURRET_NAME = "Turret";
    static final String WEBCAM_NAME = "Webcam 1";
    static final String IMU_NAME    = "imu";

    // ========================== SETUP NUMBERS ==========================
    static final double TURRET_POS_CENTER = 0.38;          // straight ahead (put YOUR number here)
    static final double TURRET_POS_MIN = 0.0, TURRET_POS_MAX = 1.0;
    static final double TURRET_DEG_PER_FULL_RANGE = 85.0;
    static final double TURRET_POS_SIGN = -1.0;
    static final double TURRET_POS_DAMPING = 0.6;          // fraction of the error fixed per camera frame
    static final double TURRET_MANUAL_SPEED = 0.5;         // manual: position per second at full stick
    static final boolean IMU_TRACKING = true;              // keep aiming with the gyro when the tag is out of view
    static final RevHubOrientationOnRobot.LogoFacingDirection HUB_LOGO = RevHubOrientationOnRobot.LogoFacingDirection.UP;
    static final RevHubOrientationOnRobot.UsbFacingDirection  HUB_USB  = RevHubOrientationOnRobot.UsbFacingDirection.FORWARD;
    static final int EXPOSURE_MS = 6;                      // Brogan's camera settings
    static final int GAIN = 240;

    static final String BLUE_TARGET = "BLUE SCORING";      // tags 42-45 (BLUE AUDIENCE 38-41 also counts)
    static final String RED_TARGET  = "RED SCORING";       // tags 30-33 (RED AUDIENCE 34-37 also counts)

    // ============================== STATE ==============================
    private Telemetry telemetry;
    private Servo turretPos;
    private IMU imu;
    private AprilTagProcessor aprilTag;
    private VisionPortal visionPortal;
    private List<AprilTagDetection> detections = new ArrayList<>();
    private boolean red = true;
    private double turretPosition = TURRET_POS_CENTER;
    private boolean manual = false;
    private boolean exposureSet = false;
    private long lastFrameTime = -1;
    private double tagHeading = 0;
    private boolean haveTagHeading = false;
    private double errorShown = 0;
    private final ElapsedTime loopTimer = new ElapsedTime();
    private final ElapsedTime seenTimer = new ElapsedTime();
    private final List<String> missing = new ArrayList<>();

    public void init(HardwareMap hw, Telemetry telemetry) {
        this.telemetry = telemetry;
        turretPos = hw.tryGet(Servo.class, TURRET_NAME);
        if (turretPos == null) missing.add("Servo \"" + TURRET_NAME + "\" (must be type Servo)");

        if (IMU_TRACKING) {
            imu = hw.tryGet(IMU.class, IMU_NAME);
            if (imu == null) missing.add("IMU \"" + IMU_NAME + "\" (no gyro tracking)");
            else imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(HUB_LOGO, HUB_USB)));
        }

        WebcamName webcam = hw.tryGet(WebcamName.class, WEBCAM_NAME);
        if (webcam == null) {
            missing.add("Webcam \"" + WEBCAM_NAME + "\" (auto-aim off)");
        } else {
            aprilTag = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                    .setDrawTagID(false).setDrawTagOutline(false)
                    .setDrawAxes(false).setDrawCubeProjection(false)
                    .setOutputUnits(DistanceUnit.CM, AngleUnit.DEGREES)
                    .build();
            visionPortal = new VisionPortal.Builder()
                    .setCamera(webcam)
                    .setCameraResolution(new Size(640, 480))
                    .enableLiveView(false)
                    .addProcessor(aprilTag)
                    .build();
        }
    }

    /** true = RED alliance, false = BLUE. Call in init_loop() before START. */
    public void setAlliance(boolean red) { this.red = red; }

    public void start() {
        if (imu != null) imu.resetYaw();
        haveTagHeading = false;
        loopTimer.reset();
        seenTimer.reset();
        if (turretPos != null) turretPos.setPosition(turretPosition);
    }

    /** Call every loop. Pass gamepad2 for manual mode (Y toggles, right stick turns), or null. */
    public void update(Gamepad driver2) {
        for (String m : missing) telemetry.addData("MISSING", m);
        if (turretPos == null) return;
        trySetExposure();

        String targetName = red ? RED_TARGET : BLUE_TARGET;
        AprilTagDetection target = null;
        if (aprilTag != null) {
            detections = aprilTag.getDetections();
            target = getTarget(targetName);
        }
        double yaw = (imu != null) ? imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) : Double.NaN;
        double dt = loopTimer.seconds();
        loopTimer.reset();
        if (driver2 != null && driver2.yWasPressed()) manual = !manual;

        String mode;
        if (manual && driver2 != null) {
            double x = driver2.right_stick_x;
            if (Math.abs(x) > 0.1) {
                turretPosition = Range.clip(turretPosition - x * TURRET_MANUAL_SPEED * dt, TURRET_POS_MIN, TURRET_POS_MAX);
            }
            mode = "MANUAL (gamepad 2 right stick; Y = back to auto)";
        } else if (aprilTag == null) {
            mode = "no webcam: auto-aim can't run";
        } else if (target != null && target.ftcPose != null) {
            double bearing = target.ftcPose.bearing;   // + = tag is to the LEFT
            seenTimer.reset();
            if (!Double.isNaN(yaw)) { tagHeading = yaw + bearing; haveTagHeading = true; }
            boolean newFrame = target.frameAcquisitionNanoTime != lastFrameTime;
            lastFrameTime = target.frameAcquisitionNanoTime;
            double want = Range.clip(TURRET_POS_CENTER + TURRET_POS_SIGN * bearing / TURRET_DEG_PER_FULL_RANGE,
                    TURRET_POS_MIN, TURRET_POS_MAX);
            errorShown = (want - turretPosition) * TURRET_DEG_PER_FULL_RANGE * TURRET_POS_SIGN;
            if (newFrame) turretPosition += TURRET_POS_DAMPING * (want - turretPosition);
            mode = "AUTO-AIM at " + targetName;
        } else if (!Double.isNaN(yaw) && haveTagHeading) {
            double bearingNow = AngleUnit.normalizeDegrees(tagHeading - yaw);
            double want = Range.clip(TURRET_POS_CENTER + TURRET_POS_SIGN * bearingNow / TURRET_DEG_PER_FULL_RANGE,
                    TURRET_POS_MIN, TURRET_POS_MAX);
            errorShown = (want - turretPosition) * TURRET_DEG_PER_FULL_RANGE * TURRET_POS_SIGN;
            turretPosition = want;
            mode = "GYRO TRACK (tag out of view)"
                    + ((want <= TURRET_POS_MIN || want >= TURRET_POS_MAX) ? "  AT TURRET LIMIT" : "");
        } else {
            mode = "no tag yet, holding";
        }
        turretPos.setPosition(turretPosition);

        telemetry.addData("Turret", "%s  pos %.3f", mode, turretPosition);
        telemetry.addData("Camera sees", listSeen() + "   (aiming at " + targetName + ")");
        telemetry.addData("Aim error", "%.1f deg   (tag last seen %.2f s ago)", errorShown, seenTimer.seconds());
        telemetry.addData("Robot heading", Double.isNaN(yaw) ? "no IMU"
                : String.format("%.1f deg (turn robot LEFT = goes UP)", yaw));
    }

    public void stop() {
        if (visionPortal != null) visionPortal.close();
    }

    /** Our basket: SCORING cluster first, then AUDIENCE cluster of our color, then any single tag of our color. */
    private AprilTagDetection getTarget(String clusterName) {
        boolean blue = clusterName.equalsIgnoreCase(BLUE_TARGET);
        String audience = blue ? "BLUE AUDIENCE" : "RED AUDIENCE";
        AprilTagDetection audienceHit = null;
        for (AprilTagDetection d : detections) {
            if (d instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection c = (AprilTagClusterDetection) d;
                if (c.metadata == null || c.ftcPose == null) continue;
                if (c.metadata.name.equalsIgnoreCase(clusterName)) return c;
                if (c.metadata.name.equalsIgnoreCase(audience) && audienceHit == null) audienceHit = c;
            }
        }
        if (audienceHit != null) return audienceHit;
        int lo = blue ? 38 : 30;   // blue 38-45, red 30-37
        for (AprilTagDetection d : detections) {
            if (d instanceof AprilTagSingleDetection) {
                int id = ((AprilTagSingleDetection) d).id;
                if (id >= lo && id <= lo + 7 && d.ftcPose != null) return d;
            }
        }
        return null;
    }

    private String listSeen() {
        if (detections == null || detections.isEmpty()) return "nothing";
        StringBuilder sb = new StringBuilder();
        for (AprilTagDetection d : detections) {
            if (sb.length() > 0) sb.append(", ");
            if (d instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection c = (AprilTagClusterDetection) d;
                sb.append(c.metadata != null ? c.metadata.name : "cluster?");
            } else if (d instanceof AprilTagSingleDetection) {
                sb.append("tag ").append(((AprilTagSingleDetection) d).id);
            } else {
                sb.append("?");
            }
        }
        return sb.toString();
    }

    private void trySetExposure() {
        if (exposureSet || visionPortal == null
                || visionPortal.getCameraState() != VisionPortal.CameraState.STREAMING) return;
        ExposureControl exposure = visionPortal.getCameraControl(ExposureControl.class);
        if (exposure.getMode() != ExposureControl.Mode.Manual) exposure.setMode(ExposureControl.Mode.Manual);
        exposure.setExposure(EXPOSURE_MS, TimeUnit.MILLISECONDS);
        GainControl gain = visionPortal.getCameraControl(GainControl.class);
        gain.setGain(GAIN);
        exposureSet = true;
    }
}

