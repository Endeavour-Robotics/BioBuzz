
package org.firstinspires.ftc.teamcode.RoboWarriors.TeleOp;

/*
 * TechTitansTeleOp: ONE TeleOp for Tech Titans (18989), BIOBUZZ, FTC SDK 12.0.
 * Written by Claude for Sean. It combines three things in one file:
 *   1. Mecanum driving (same stick layout as the team's ManualOP).
 *   2. HuskyLens color matching on the intake (from HuskyLensColorMatch.java, Dec 3 version:
 *      wrong color reverses the intake).
 *   3. Auto turret: Brogan M. Pratt's turret auto-align, continuous-servo version
 *      (from TurretServoMechanism / TurretTagCamera / TurretServoAutoAlign, Dec 1 version with
 *      the jitter fixes). Brogan's tuning buttons are kept as they were.
 * The GitHub repo had no Tech Titans TeleOp to start from (only empty stubs), so this file
 * stands on its own: it needs no other team file, and it changes no other file.
 * Untested on the robot.
 *
 * ======================= ALLIANCE (pick before every match) =======================
 *   During INIT (after pressing INIT, before START), press on either gamepad:
 *     X = BLUE alliance      B = RED alliance
 *   The Driver Hub shows the pick in big letters. It sets BOTH the ball colors the intake
 *   keeps AND the scoring tags the turret aims at. It is locked once you press START.
 *
 * ======================= CONTROLS (gamepad 1 = driver, gamepad 2 = outtake) =======================
 *   PlayStation controller: A = cross (X), B = circle (O), X = square, Y = triangle,
 *   BACK = SHARE.
 *     left stick           drive forward/back + strafe
 *     right stick X        turn
 *     A                    intake is ON from the start; A turns it OFF/ON
 *     GAMEPAD 2: X         outtake ON/OFF (click once, stays on; both outtake motors)
 *     GAMEPAD 2: Y         turret AUTO / MANUAL; in MANUAL the right stick turns it
 *     hold B               intake REVERSE (beats everything)
 *     (turret)             auto-aim is ALWAYS on; no button turns it off
 *     hold RB / LB         lifters UP / DOWN (both lifter servos, mirrored)
 *     BACK (SHARE on PS)   color matching ON/OFF (starts ON)
 *     hold left stick in   turret test spin at 0.3 (checks the servo is in continuous mode)
 *     D-pad L/R            turret P gain  -/+   (Brogan's live tuning)
 *     D-pad U/D            turret D gain  +/-   (Brogan's live tuning)
 *     right stick click    tuning step size     (Brogan's live tuning; was B)
 *
 * ======================= WHO CONTROLS THE INTAKE (top wins) =======================
 *   1. Driver holds B                         -> reverse
 *   2. Camera sees the other alliance's color -> reverse to push it out (G408)
 *   3. Driver turned the intake ON (A)        -> intake
 *   4. Camera sees a ball we want             -> intake on its own, then keeps
 *                                                running INTAKE_HOLD_SEC after
 *   5. Otherwise                              -> stop
 *   So color matching never stops a ball you want; it only rejects wrong ones and helps
 *   pick up right ones. Press BACK to turn it off if the camera acts up.
 *
 * ======================= ROBOT CONFIGURATION NAMES =======================
 *   Check these against the Tech Titans config on the Driver Hub. Change the names in the
 *   "NAMES" section below if they differ. Anything missing is skipped and shown on the
 *   Driver Hub instead of crashing.
 *     Drive motors:   Front Left (or FrontLeft), FrontRight, BackLeft, BackRight (left side reversed,
 *                     same as the team's TechTitansNoahDrive test)
 *     Intake motor:   Intake
 *     HuskyLens:      Husky      (Expansion Hub I2C bus 1, type "HuskyLens")
 *     Turret servo:   Turret     (port type must be "Continuous Rotation Servo")
 *     Webcam:         Webcam 1   (camera mounted on the turret)
 *
 * ======================= HUSKYLENS COLORS =======================
 *   Color Recognition, "Learn Multiple" on. Teach YELLOW first (ID 1), then RED (ID 2),
 *   then BLUE (ID 3). If taught in another order, change the IDs below.
 */

import android.util.Size;

import com.qualcomm.hardware.dfrobot.HuskyLens;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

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

@TeleOp(name = "TechTitans TeleOp", group = "TechTitans")
public class TechTitansTeleOp extends OpMode {

    // =============================== NAMES ===============================
    static final String FRONT_LEFT  = "Front Left";   // also tries "FrontLeft"
    static final String FRONT_RIGHT = "FrontRight";
    static final String BACK_LEFT   = "BackLeft";
    static final String BACK_RIGHT  = "BackRight";
    static final String INTAKE_NAME    = "Intake";
    static final String HUSKYLENS_NAME = "Husky";
    static final String TURRET_NAME    = "Turret";
    static final String WEBCAM_NAME    = "Webcam 1";
    static final String RIGHT_LIFT_NAME = "RightLifter";
    static final String LEFT_LIFT_NAME  = "LeftLift";
    static final String OUTTAKE1_NAME   = "First Outtake";
    static final String OUTTAKE2_NAME   = "Second Outtake";

    // ============================== OUTTAKE ==============================
    // Gamepad 2 X turns both outtake motors on and they stay on until X again.
    // If a wheel spins the wrong way, flip its direction here.
    static final double OUTTAKE_POWER = 1.0;    // First Outtake
    static final double OUTTAKE2_POWER = 1.0;   // Second Outtake (0.0 to 1.0)
    static final DcMotorSimple.Direction OUTTAKE1_DIRECTION = DcMotorSimple.Direction.REVERSE;
    static final DcMotorSimple.Direction OUTTAKE2_DIRECTION = DcMotorSimple.Direction.REVERSE;

    // ============================== LIFTERS ==============================
    // Hold RB to raise, LB to lower. They move smoothly and stop when you let go.
    // The left servo is mirrored (1 - position). If one goes the wrong way, flip its REVERSED.
    static final double LIFT_SPEED = 0.8;       // servo position per second while held
    static final double LIFT_MIN = 0.0, LIFT_MAX = 1.0;   // narrow these if a lifter hits a stop
    static final boolean LEFT_LIFT_MIRRORED = true;
    // goBILDA Dual Mode servos turn 300 degrees, but the FTC default signal only uses about 270
    // of it. This widens the signal to 500-2500 us so the lifters get the full 300 degrees.
    static final boolean LIFT_FULL_RANGE = true;
    static final double LIFT_CR_POWER = 1.0;    // only used if the lifters are set up as Continuous Rotation

    // =============================== DRIVE ===============================
    // Same stick layout and mecanum math as Robo Warriors' ManualOP: left stick Y = forward/back,
    // left stick X = crab walk, right stick X = turn. Robo Warriors reverse the two LEFT motors.
    // WHEEL CHECK: prop the robot up, push the left stick straight forward. Every wheel should
    // roll forward. Flip the REVERSED setting of any wheel that rolls backward.
    static final boolean FL_REVERSED = false;  // flipped Dec 4: front left ran backward
    static final boolean BL_REVERSED = true;
    static final boolean FR_REVERSED = false;
    static final boolean BR_REVERSED = false;
    static final double DEAD_ZONE = 0.05;
    static final double DRIVE_SPEED = 1.0;          // lower (e.g. 0.7) for a gentler robot

    // =============================== INTAKE ==============================
    static final double INTAKE_POWER = 1.0;
    static final DcMotorSimple.Direction INTAKE_DIRECTION = DcMotorSimple.Direction.REVERSE;
    static final double INTAKE_HOLD_SEC = 1.0;      // keep pulling this long after a right ball leaves view
    static final double EJECT_POWER = 0.7;          // reverse power for a wrong ball
    static final double EJECT_HOLD_SEC = 0.75;      // keep reversing this long after it leaves view

    // =========================== COLOR MATCHING ==========================
    enum BallColor { NONE, YELLOW, RED, BLUE }
    static final boolean PICK_UP_YELLOW = true;
    static final int YELLOW_ID = 1;
    // Swapped Dec 4: on your HuskyLens blue was taught as ID 2 and red as ID 3.
    // If red and blue ever come out backwards again, swap these two numbers.
    static final int RED_ID    = 3;
    static final int BLUE_ID   = 2;
    static final int MIN_BOX_AREA = 400;            // pixels (HuskyLens screen is 320 x 240)
    // A wrong-color ball only reverses the intake when it is RIGHT IN FRONT of the intake,
    // i.e. its box on the HuskyLens is at least this big. Far-away balls are ignored.
    // Tune: hold a ball where the intake grabs it, read "box ___ px" on the Driver Hub,
    // and set this a bit below that number. Bigger = has to be closer.
    static final int EJECT_MIN_AREA = 6000;

    // =============================== TURRET ==============================
    static final String BLUE_TARGET = "BLUE SCORING";  // tags 42-45
    static final String RED_TARGET  = "RED SCORING";   // tags 30-33
    static final boolean TURRET_REVERSED = false;      // flip if it turns AWAY from the tag
    // Only used if "Turret" is set up as a regular Servo instead of Continuous Rotation:
    static final double TURRET_POS_CENTER = 0.38;      // where it starts (straight ahead, hopefully)
    static final double TURRET_POS_MIN = 0.0, TURRET_POS_MAX = 1.0;
    static final double TURRET_DEG_PER_FULL_RANGE = 85.0;  // how far the TURRET turns from position 0 to 1
    // (270 for a REV Smart Servo, direct drive; change if geared)
    static final double TURRET_POS_DAMPING = 0.6;      // fraction of the error fixed per camera frame (lower = smoother)
    static final double TURRET_POS_TOLERANCE_DEG = 2.0;
    static final double TURRET_POS_SIGN = -1.0;        // set to 1.0 if it swings AWAY from the tag
    // Your webcam is bolted to the FRAME, not to the turret, so when the turret turns the camera
    // still sees the tag at the same angle. So the turret goes straight to the angle the camera
    // reports (center + bearing) instead of chasing the error. Set true only if the camera
    // ever gets mounted ON the turret.
    static final boolean CAMERA_ON_TURRET = false;
    // The camera only sees about 25-30 degrees each side of straight ahead. When the robot turns
    // further than that, the tag leaves the picture. Then the turret keeps tracking with the
    // Control Hub's built-in gyro (IMU): it remembers where the tag was and turns the turret as
    // the robot turns. Set false to turn this off (turret then just holds when the tag is lost).
    static final boolean IMU_TRACKING = true;
    // How the Control Hub is mounted. Check on the Driver Hub: turn the robot LEFT by hand and
    // "Robot heading" should go UP. If it goes down or doesn't change, fix these two lines.
    static final RevHubOrientationOnRobot.LogoFacingDirection HUB_LOGO = RevHubOrientationOnRobot.LogoFacingDirection.UP;
    static final RevHubOrientationOnRobot.UsbFacingDirection  HUB_USB  = RevHubOrientationOnRobot.UsbFacingDirection.FORWARD;
    static final double TURRET_MANUAL_SPEED = 0.5;     // gamepad 2 manual aim: position per second at full stick
    static final double TURRET_MAX_POWER = 0.5;        // no position limits on a CR servo: keep low
    static final double TURRET_MIN_POWER = 0.12;       // smallest power that actually moves it
    static final double ANGLE_TOLERANCE = 2.0;         // degrees: inside this, stop
    static final double TAG_LOST_HOLD_SEC = 0.3;       // short tag dropout: keep last power
    static final double STALE_FRAME_SEC = 0.25;        // camera frame older than this: stop
    static final int EXPOSURE_MS = 6;                  // Brogan's camera settings
    static final int GAIN = 240;

    // ============================== STATE ===============================
    private BallColor alliance = BallColor.RED;
    private boolean alliancePicked = false;

    private DcMotor frontLeft, frontRight, backLeft, backRight, intake;
    private HuskyLens huskyLens;
    private CRServo turret;
    private Servo turretPos;          // used instead if the config says plain Servo
    private double turretPosition = Double.NaN;
    private boolean turretManual = false;                     // gamepad 2 Y toggles
    private final ElapsedTime manualTimer = new ElapsedTime();
    private double turretCenter = TURRET_POS_CENTER;          // live-tuned with D-pad L/R
    private double turretDegRange = TURRET_DEG_PER_FULL_RANGE; // live-tuned with D-pad U/D
    private Servo rightLift, leftLift;
    private CRServo rightLiftCR, leftLiftCR;   // used instead if the config says Continuous Rotation Servo
    private DcMotor outtake1, outtake2;
    private boolean outtakeOn = false;
    private double liftPos = Double.NaN;
    private final ElapsedTime liftTimer = new ElapsedTime();
    private AprilTagProcessor aprilTag;
    private VisionPortal visionPortal;
    private final List<String> missing = new ArrayList<>();
    private IMU imu;                       // Control Hub gyro, for tracking when the tag is out of view
    private double tagHeading = 0;         // where the tag is, in robot-heading degrees
    private boolean haveTagHeading = false;

    // intake
    private boolean intakeOn = true;   // intake starts ON and stays on; A turns it off/on
    private boolean colorMatchOn = true;
    private final ElapsedTime sinceRightBall = new ElapsedTime();
    private boolean rightBallSeenOnce = false;
    private final ElapsedTime sinceWrongBall = new ElapsedTime();
    private boolean wrongBallSeenOnce = false;
    private int closestArea = 0;

    // turret (Brogan's PD, continuous-servo version)
    private double kP = 0.02;
    private double kD = 0.0;
    private final double goalX = 0;
    private double lastError = 0;
    private boolean hadTarget = false;
    private double turretPower = 0;
    private double errorShown = 0;
    private long lastFrameTime = -1;
    private int dropouts = 0;
    private boolean exposureSet = false;
    private final ElapsedTime pdTimer = new ElapsedTime();
    private final ElapsedTime frameTimer = new ElapsedTime();
    private final ElapsedTime seenTimer = new ElapsedTime();
    private List<AprilTagDetection> detections = new ArrayList<>();

    // Brogan's live tuning
    double[] stepSizes = {0.1, 0.01, 0.001, 0.0001, 0.00001, 0.000001, 0.0000001};
    int stepIndex = 2;

    // =====================================================================

    @Override
    public void init() {
        HardwareMap hw = hardwareMap;

        frontLeft  = getMotor(hw, FRONT_LEFT);
        frontRight = getMotor(hw, FRONT_RIGHT);
        backLeft   = getMotor(hw, BACK_LEFT);
        backRight  = getMotor(hw, BACK_RIGHT);
        if (frontLeft == null && frontRight == null && backLeft == null && backRight == null) {
            missing.add("NO drive motors found: make the Tech Titans config the ACTIVE one");
        }
        if (frontLeft != null)  frontLeft.setDirection(dir(FL_REVERSED));
        if (frontRight != null) frontRight.setDirection(dir(FR_REVERSED));
        if (backLeft != null)   backLeft.setDirection(dir(BL_REVERSED));
        if (backRight != null)  backRight.setDirection(dir(BR_REVERSED));

        intake = getMotor(hw, INTAKE_NAME);
        if (intake != null) intake.setDirection(INTAKE_DIRECTION);

        huskyLens = hw.tryGet(HuskyLens.class, HUSKYLENS_NAME);
        if (huskyLens == null) {
            missing.add("HuskyLens \"" + HUSKYLENS_NAME + "\" (color matching off)");
        } else {
            if (!huskyLens.knock()) missing.add("HuskyLens not answering: check the I2C cable");
            huskyLens.selectAlgorithm(HuskyLens.Algorithm.COLOR_RECOGNITION);
        }

        turret = hw.tryGet(CRServo.class, TURRET_NAME);
        if (turret == null) turretPos = hw.tryGet(Servo.class, TURRET_NAME);
        if (turret == null && turretPos == null) {
            missing.add("Turret servo \"" + TURRET_NAME + "\" (turret off)");
        } else if (turret != null) {
            turret.setDirection(TURRET_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
            turret.setPower(0);
        }

        if (IMU_TRACKING) {
            imu = hw.tryGet(IMU.class, "imu");
            if (imu == null) {
                missing.add("IMU \"imu\" (turret won't track once the tag leaves the camera)");
            } else {
                imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(HUB_LOGO, HUB_USB)));
            }
        }

        outtake1 = getMotor(hw, OUTTAKE1_NAME);
        outtake2 = getMotor(hw, OUTTAKE2_NAME);
        if (outtake1 != null) outtake1.setDirection(OUTTAKE1_DIRECTION);
        if (outtake2 != null) outtake2.setDirection(OUTTAKE2_DIRECTION);

        // try the name as written plus common spellings ("Right Lifter", "RightLifter", "Right Lift", "RightLift")
        for (String n : nameVariants(RIGHT_LIFT_NAME)) {
            if (rightLift == null && rightLiftCR == null) rightLift = hw.tryGet(Servo.class, n);
            if (rightLift == null && rightLiftCR == null) rightLiftCR = hw.tryGet(CRServo.class, n);
        }
        for (String n : nameVariants(LEFT_LIFT_NAME)) {
            if (leftLift == null && leftLiftCR == null) leftLift = hw.tryGet(Servo.class, n);
            if (leftLift == null && leftLiftCR == null) leftLiftCR = hw.tryGet(CRServo.class, n);
        }
        if (LIFT_FULL_RANGE) { widenPwm(rightLift); widenPwm(leftLift); }
        if (rightLift == null && rightLiftCR == null) missing.add("Servo \"" + RIGHT_LIFT_NAME + "\" (lifter)");
        if (leftLift == null && leftLiftCR == null)   missing.add("Servo \"" + LEFT_LIFT_NAME + "\" (lifter)");

        WebcamName webcam = hw.tryGet(WebcamName.class, WEBCAM_NAME);
        if (webcam == null) {
            missing.add("Webcam \"" + WEBCAM_NAME + "\" (auto-aim off)");
        } else {
            aprilTag = new AprilTagProcessor.Builder()
                    .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                    .setDrawTagID(false)
                    .setDrawTagOutline(false)
                    .setDrawAxes(false)
                    .setDrawCubeProjection(false)
                    .setOutputUnits(DistanceUnit.CM, AngleUnit.DEGREES)
                    .build();
            visionPortal = new VisionPortal.Builder()
                    .setCamera(webcam)
                    .setCameraResolution(new Size(640, 480))
                    .enableLiveView(false)   // less lag
                    .addProcessor(aprilTag)
                    .build();
        }
    }

    /** "Right Lifter" -> Right Lifter, RightLifter, Right Lift, RightLift (and lower-case versions). */
    private static List<String> nameVariants(String name) {
        List<String> out = new ArrayList<>();
        String[] bases = { name, name.endsWith("er") ? name.substring(0, name.length() - 2) : name + "er" };
        for (String b : bases) {
            for (String v : new String[] { b, b.replace(" ", ""), b.toLowerCase(), b.replace(" ", "").toLowerCase() }) {
                if (!out.contains(v)) out.add(v);
            }
        }
        return out;
    }

    private static void widenPwm(Servo s) {
        if (s instanceof PwmControl) ((PwmControl) s).setPwmRange(new PwmControl.PwmRange(500, 2500));
    }

    private static DcMotorSimple.Direction dir(boolean reversed) {
        return reversed ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD;
    }

    private DcMotor getMotor(HardwareMap hw, String name) {
        DcMotor m = hw.tryGet(DcMotor.class, name);
        if (m == null && name.contains(" ")) m = hw.tryGet(DcMotor.class, name.replace(" ", ""));
        if (m == null) {
            missing.add("Motor \"" + name + "\"");
            return null;
        }
        m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        m.setPower(0);
        return m;
    }

    @Override
    public void init_loop() {
        trySetExposure();

        if (gamepad1.xWasPressed() || gamepad2.xWasPressed()) { alliance = BallColor.BLUE; alliancePicked = true; }
        if (gamepad1.bWasPressed() || gamepad2.bWasPressed()) { alliance = BallColor.RED;  alliancePicked = true; }

        telemetry.addLine("ALLIANCE: " + alliance + (alliancePicked ? "" : "  (not picked yet!)"));
        telemetry.addLine("Press X = BLUE,  B = RED  (either gamepad)");
        telemetry.addData("Camera", visionPortal == null ? "none" : (exposureSet ? "ready" : "waiting..."));
        for (String m : missing) telemetry.addData("MISSING", m);
        telemetry.update();
    }

    @Override
    public void start() {
        pdTimer.reset();
        frameTimer.reset();
        seenTimer.reset();
        liftTimer.reset();
        if (imu != null) imu.resetYaw();
        haveTagHeading = false;
        // clear any button presses from INIT so nothing toggles by itself at START
        gamepad1.aWasPressed(); gamepad1.xWasPressed(); gamepad2.xWasPressed(); gamepad2.bWasPressed(); gamepad2.yWasPressed();
        gamepad1.backWasPressed(); gamepad1.rightStickButtonWasPressed();
    }

    @Override
    public void loop() {
        trySetExposure();
        drive();
        runIntake();
        runTurret();
        runOuttake();
        runLifters();
        tuning();
        telemetry.update();
    }

    // ============================== DRIVE ===============================
    private void drive() {
        double fb = -gamepad1.left_stick_y;   // forward/back (stick y is backwards)
        double cw = gamepad1.left_stick_x;    // strafe
        double rt = gamepad1.right_stick_x;   // turn
        if (Math.abs(fb) < DEAD_ZONE) fb = 0;
        if (Math.abs(cw) < DEAD_ZONE) cw = 0;
        if (Math.abs(rt) < DEAD_ZONE) rt = 0;

        double fl = fb + cw + rt;
        double bl = fb - cw + rt;
        double fr = fb - cw - rt;
        double br = fb + cw - rt;
        double max = Math.max(1.0, Math.max(Math.max(Math.abs(fl), Math.abs(bl)), Math.max(Math.abs(fr), Math.abs(br))));

        setPower(frontLeft,  DRIVE_SPEED * fl / max);
        setPower(backLeft,   DRIVE_SPEED * bl / max);
        setPower(frontRight, DRIVE_SPEED * fr / max);
        setPower(backRight,  DRIVE_SPEED * br / max);
        telemetry.addData("Drive power", "FL %.2f  FR %.2f  BL %.2f  BR %.2f",
                DRIVE_SPEED * fl / max, DRIVE_SPEED * fr / max, DRIVE_SPEED * bl / max, DRIVE_SPEED * br / max);
    }

    private void setPower(DcMotor m, double p) {
        if (m != null) m.setPower(p);
    }

    // ========================= INTAKE + COLOR ===========================
    private boolean isWanted(BallColor c) {
        return c == alliance || (PICK_UP_YELLOW && c == BallColor.YELLOW);
    }

    private void runIntake() {
        if (gamepad1.aWasPressed()) intakeOn = !intakeOn;
        if (gamepad1.backWasPressed()) colorMatchOn = !colorMatchOn;

        BallColor seen = (colorMatchOn && huskyLens != null) ? closestColor() : BallColor.NONE;

        // Update the color timers first.
        if (isWanted(seen)) {
            sinceRightBall.reset();
            rightBallSeenOnce = true;
            wrongBallSeenOnce = false;
        } else if (seen != BallColor.NONE && closestArea >= EJECT_MIN_AREA) {
            // wrong color AND close enough to be at the intake
            sinceWrongBall.reset();
            wrongBallSeenOnce = true;
            rightBallSeenOnce = false;
        }
        boolean ejecting = wrongBallSeenOnce && sinceWrongBall.seconds() < EJECT_HOLD_SEC;
        boolean pickingUp = rightBallSeenOnce && sinceRightBall.seconds() < INTAKE_HOLD_SEC;
        if (!ejecting) wrongBallSeenOnce = false;
        if (!pickingUp) rightBallSeenOnce = false;

        double power;
        String why;
        if (gamepad1.b) {
            power = -EJECT_POWER;  why = "MANUAL REVERSE";
        } else if (ejecting) {
            power = -EJECT_POWER;  why = (seen == BallColor.YELLOW) ? "YELLOW (ignored): reversing"
                    : "OTHER ALLIANCE COLOR: reversing";
        } else if (intakeOn) {
            power = INTAKE_POWER;  why = "ON (A)";
        } else if (pickingUp) {
            power = INTAKE_POWER;  why = "RIGHT COLOR: intaking";
        } else {
            power = 0;             why = "OFF";
        }
        setPower(intake, power);

        telemetry.addData("Alliance", alliance);
        telemetry.addData("Intake", "%s (%.2f)", why, power);
        telemetry.addData("Color match", huskyLens == null ? "no HuskyLens"
                : (colorMatchOn ? "ON, seeing " + seen + " (box " + closestArea + " px, reverses at " + EJECT_MIN_AREA + ")" : "OFF (BACK)"));
    }

    /** Color of the closest ball (biggest box) the HuskyLens sees, if big enough. */
    private BallColor closestColor() {
        HuskyLens.Block[] blocks = huskyLens.blocks();
        BallColor best = BallColor.NONE;
        int bestArea = 0;
        closestArea = 0;
        for (HuskyLens.Block b : blocks) {
            BallColor color;
            if (b.id == YELLOW_ID) color = BallColor.YELLOW;
            else if (b.id == RED_ID) color = BallColor.RED;
            else if (b.id == BLUE_ID) color = BallColor.BLUE;
            else continue;
            int area = b.width * b.height;
            if (area >= MIN_BOX_AREA && area > bestArea) {
                bestArea = area;
                best = color;
                closestArea = area;
            }
        }
        return best;
    }

    // ============================== TURRET ==============================
    private void runTurret() {
        if (turret == null && turretPos == null) {
            telemetry.addData("Turret", "no turret servo");
            return;
        }
        if (turret == null) { runPositionTurret(); return; }

        String targetName = (alliance == BallColor.BLUE) ? BLUE_TARGET : RED_TARGET;
        AprilTagDetection target = null;
        if (aprilTag != null) {
            detections = aprilTag.getDetections();
            target = getCluster(targetName);
        }

        String mode;
        if (gamepad1.left_stick_button) {
            turretTestSpin(0.3);
            mode = "TEST SPIN (left stick in)";
        } else if (aprilTag != null) {   // auto-aim is always on
            turretUpdate(target);
            mode = "AUTO-AIM at " + targetName;
        } else {
            turretStop();
            mode = "no webcam: auto-aim can't run";
        }

        telemetry.addData("Turret", "%s  power %.2f", mode, turretPower);
        telemetry.addData("Target seen", describe(target));
        telemetry.addData("Aim error", "%.1f deg   (tag last seen %.2f s ago, %d dropouts)",
                errorShown, seenTimer.seconds(), dropouts);
    }

    /**
     * Turret set up as a regular (position) servo: nudge its position toward the tag a little
     * every loop, and hold still when the tag is lost. Brogan's PD above is for a continuous
     * servo and is left as it was.
     */
    private void runPositionTurret() {
        String targetName = (alliance == BallColor.BLUE) ? BLUE_TARGET : RED_TARGET;
        AprilTagDetection target = null;
        if (aprilTag != null) {
            detections = aprilTag.getDetections();
            target = getCluster(targetName);
        }
        if (Double.isNaN(turretPosition)) turretPosition = TURRET_POS_CENTER;
        if (gamepad2.yWasPressed()) turretManual = !turretManual;
        double yaw = (imu != null) ? imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES) : Double.NaN;
        double dt = manualTimer.seconds();
        manualTimer.reset();
        String mode;
        if (turretManual) {
            // Gamepad 2 aims by hand: right stick left/right. Also the way to measure the turret:
            // push it to pos 0.000 and 1.000 and see how many degrees the TURRET turned between
            // them; that number is TURRET_DEG_PER_FULL_RANGE.
            double x = gamepad2.right_stick_x;
            if (Math.abs(x) > 0.1) {
                turretPosition = Range.clip(turretPosition - x * TURRET_MANUAL_SPEED * dt,
                        TURRET_POS_MIN, TURRET_POS_MAX);
            }
            mode = "MANUAL (gamepad 2 right stick; Y = back to auto)";
        } else if (aprilTag == null) {
            mode = "no webcam: auto-aim can't run";
        } else if (gamepad1.left_stick_button) {
            // Calibration: send the turret to center. It should point straight ahead,
            // the same way the camera points. If not, nudge with D-pad left/right.
            turretPosition = turretCenter;
            mode = "CENTER CHECK (left stick in): should face straight ahead";
        } else if (target != null && target.ftcPose != null) {
            double bearing = target.ftcPose.bearing;   // + = tag is to the LEFT of the camera
            seenTimer.reset();
            if (!Double.isNaN(yaw)) {                   // remember where the tag is, for when it leaves the picture
                tagHeading = yaw + bearing;
                haveTagHeading = true;
            }
            boolean newFrame = target.frameAcquisitionNanoTime != lastFrameTime;
            lastFrameTime = target.frameAcquisitionNanoTime;
            if (!CAMERA_ON_TURRET) {
                // Fixed camera: the tag's angle from the robot IS where the turret should point.
                double want = Range.clip(turretCenter + TURRET_POS_SIGN * bearing / turretDegRange,
                        TURRET_POS_MIN, TURRET_POS_MAX);
                errorShown = (want - turretPosition) * turretDegRange * TURRET_POS_SIGN;
                if (newFrame) turretPosition += TURRET_POS_DAMPING * (want - turretPosition);
            } else {
                double error = goalX - bearing;
                errorShown = error;
                // Move only once per NEW camera frame. Moving every loop on the same old frame
                // overshoots, which made it tick back and forth.
                if (newFrame && Math.abs(error) > TURRET_POS_TOLERANCE_DEG) {
                    double step = TURRET_POS_SIGN * TURRET_POS_DAMPING * error / turretDegRange;
                    turretPosition = Range.clip(turretPosition + step, TURRET_POS_MIN, TURRET_POS_MAX);
                }
            }
            mode = "AUTO-AIM (position servo) at " + targetName;
        } else if (!CAMERA_ON_TURRET && !Double.isNaN(yaw) && haveTagHeading) {
            // Tag is out of the camera's view: keep aiming where it was, using the gyro.
            double bearingNow = AngleUnit.normalizeDegrees(tagHeading - yaw);
            double want = Range.clip(turretCenter + TURRET_POS_SIGN * bearingNow / turretDegRange,
                    TURRET_POS_MIN, TURRET_POS_MAX);
            errorShown = (want - turretPosition) * turretDegRange * TURRET_POS_SIGN;
            turretPosition = want;
            mode = "GYRO TRACK (tag out of view) at " + targetName
                    + ((want <= TURRET_POS_MIN || want >= TURRET_POS_MAX) ? "  AT TURRET LIMIT" : "");
        } else {
            mode = "AUTO-AIM (position servo): no tag, holding";
        }
        turretPos.setPosition(turretPosition);
        telemetry.addData("Turret", "%s  pos %.3f", mode, turretPosition);
        telemetry.addData("Turret setup", "center %.3f (D-pad L/R)   deg per range %.0f (D-pad U/D)",
                turretCenter, turretDegRange);
        telemetry.addData("Target seen", describe(target));
        telemetry.addData("Camera sees", listSeen() + "   (aiming at " + targetName + ")");
        telemetry.addData("Aim error", "%.1f deg   (tag last seen %.2f s ago)", errorShown, seenTimer.seconds());
        telemetry.addData("Robot heading", Double.isNaN(yaw) ? "no IMU"
                : String.format("%.1f deg (turn robot LEFT = goes UP)", yaw));
    }

    private void turretTestSpin(double p) {
        turretPower = Range.clip(p, -TURRET_MAX_POWER, TURRET_MAX_POWER);
        turret.setPower(turretPower);
        hadTarget = false;
    }

    private void turretStop() {
        turretPower = 0;
        turret.setPower(0);
        hadTarget = false;
        lastError = 0;
    }

    /** Brogan's PD on the tag bearing, sending power to the CR servo (Dec 1 jitter fixes). */
    private void turretUpdate(AprilTagDetection cur) {
        if (cur == null || cur.ftcPose == null) {
            if (hadTarget && seenTimer.seconds() < TAG_LOST_HOLD_SEC) {
                turret.setPower(turretPower);   // short dropout: keep turning
                return;
            }
            if (hadTarget) dropouts++;
            turretStop();
            return;
        }
        seenTimer.reset();

        if (cur.frameAcquisitionNanoTime == lastFrameTime) {
            if (frameTimer.seconds() > STALE_FRAME_SEC) turretStop();
            return;                             // same frame as last loop: keep its power
        }
        lastFrameTime = cur.frameAcquisitionNanoTime;
        frameTimer.reset();

        double deltaTime = pdTimer.seconds();
        pdTimer.reset();

        double error = goalX - cur.ftcPose.bearing;
        errorShown = error;
        double dTerm = 0;
        if (hadTarget && deltaTime > 0) dTerm = ((error - lastError) / deltaTime) * kD;
        lastError = error;
        hadTarget = true;

        if (Math.abs(error) < ANGLE_TOLERANCE) {
            turretPower = 0;
        } else {
            turretPower = error * kP + dTerm;
            if (Math.abs(turretPower) < TURRET_MIN_POWER) turretPower = Math.copySign(TURRET_MIN_POWER, error);
            turretPower = Range.clip(turretPower, -TURRET_MAX_POWER, TURRET_MAX_POWER);
        }
        turret.setPower(turretPower);
    }

    /**
     * Finds our alliance's goal. Your field's red basket carries the RED AUDIENCE tags (34-37),
     * so BOTH tag sets of our color count: red = RED SCORING (30-33) or RED AUDIENCE (34-37),
     * blue = BLUE SCORING (42-45) or BLUE AUDIENCE (38-41). SCORING wins if both are seen.
     */
    private AprilTagDetection getCluster(String clusterName) {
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
        // Fallback: a single tag of our color on its own.
        int lo = blue ? 38 : 30;   // blue 38-45, red 30-37
        for (AprilTagDetection d : detections) {
            if (d instanceof AprilTagSingleDetection) {
                int id = ((AprilTagSingleDetection) d).id;
                if (id >= lo && id <= lo + 7 && d.ftcPose != null) return d;
            }
        }
        return null;
    }

    /** What the camera sees right now, e.g. "BLUE SCORING, tag 20". Shows why it won't aim. */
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

    private String describe(AprilTagDetection d) {
        if (d == null) return "none (" + detections.size() + " detections)";
        if (d.ftcPose == null) return "seen, no pose";
        return String.format("bearing %.1f deg, range %.0f cm", d.ftcPose.bearing, d.ftcPose.range);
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

    // ===================== BROGAN'S LIVE TUNING (gamepad1) =====================
    private void tuning() {
        if (turret == null && turretPos != null) {
            // Position-servo turret: Brogan's kP/kD don't apply, so the D-pad sets up the aim.
            // Left/right also MOVE the turret to the new center right away so you can see it.
            if (gamepad1.dpadLeftWasPressed())  { turretCenter = Range.clip(turretCenter - 0.01, 0, 1); turretPosition = turretCenter; }
            if (gamepad1.dpadRightWasPressed()) { turretCenter = Range.clip(turretCenter + 0.01, 0, 1); turretPosition = turretCenter; }
            if (gamepad1.dpadUpWasPressed())    turretDegRange = Math.min(600, turretDegRange * 1.25); // turns LESS
            if (gamepad1.dpadDownWasPressed())  turretDegRange = Math.max(20, turretDegRange * 0.8);   // turns MORE
            return;
        }
        if (gamepad1.rightStickButtonWasPressed()) stepIndex = (stepIndex + 1) % stepSizes.length;   // was B; B is intake reverse now
        if (gamepad1.dpadLeftWasPressed())  kP -= stepSizes[stepIndex];
        if (gamepad1.dpadRightWasPressed()) kP += stepSizes[stepIndex];
        if (gamepad1.dpadUpWasPressed())    kD += stepSizes[stepIndex];
        if (gamepad1.dpadDownWasPressed())  kD -= stepSizes[stepIndex];
        telemetry.addData("Tuning P / D", "%.7f / %.7f  (gp1 D-pad)", kP, kD);
        telemetry.addData("Step size", "%.7f  (right stick click)", stepSizes[stepIndex]);
    }

    // ============================== OUTTAKE ==============================
    private void runOuttake() {
        if (outtake1 == null && outtake2 == null) { telemetry.addData("Outtake", "none"); return; }
        if (gamepad2.xWasPressed()) outtakeOn = !outtakeOn;   // second driver runs the outtake
        double power = outtakeOn ? OUTTAKE_POWER : 0;
        setPower(outtake1, power);
        setPower(outtake2, outtakeOn ? OUTTAKE2_POWER : 0);
        telemetry.addData("Outtake", outtakeOn ? "ON (gamepad 2 X)" : "OFF (gamepad 2 X)");
    }

    // ============================== LIFTERS ==============================
    private void runLifters() {
        double dt = liftTimer.seconds();
        liftTimer.reset();
        int dir = (gamepad1.right_bumper ? 1 : 0) - (gamepad1.left_bumper ? 1 : 0);
        // Continuous-rotation lifters: spin while the bumper is held, stop when let go.
        if (rightLiftCR != null) rightLiftCR.setPower(dir * LIFT_CR_POWER);
        if (leftLiftCR != null)  leftLiftCR.setPower((LEFT_LIFT_MIRRORED ? -dir : dir) * LIFT_CR_POWER);
        if (rightLift == null && leftLift == null) {
            telemetry.addData("Lifters", (rightLiftCR == null && leftLiftCR == null) ? "none"
                    : "CR servos, power " + (dir * LIFT_CR_POWER) + "  (RB up / LB down)");
            return;
        }
        if (dir != 0) {
            if (Double.isNaN(liftPos)) {   // first press: start from where the servo was last told to be
                double p = rightLift != null ? rightLift.getPosition() : Double.NaN;
                liftPos = Double.isNaN(p) ? LIFT_MIN : p;
            }
            liftPos = Range.clip(liftPos + dir * LIFT_SPEED * Math.min(dt, 0.1), LIFT_MIN, LIFT_MAX);
            if (rightLift != null) rightLift.setPosition(liftPos);
            if (leftLift != null)  leftLift.setPosition(LEFT_LIFT_MIRRORED ? 1.0 - liftPos : liftPos);
        }
        telemetry.addData("Lifters", Double.isNaN(liftPos) ? "not moved yet (gp1 RB up / LB down)"
                : String.format("%.2f", liftPos));
    }

    @Override
    public void stop() {
        setPower(frontLeft, 0); setPower(frontRight, 0);
        setPower(backLeft, 0);  setPower(backRight, 0);
        setPower(intake, 0);
        setPower(outtake1, 0); setPower(outtake2, 0);
        if (turret != null) turret.setPower(0);
        if (rightLiftCR != null) rightLiftCR.setPower(0);
        if (leftLiftCR != null)  leftLiftCR.setPower(0);
        if (visionPortal != null) visionPortal.close();
    }
}