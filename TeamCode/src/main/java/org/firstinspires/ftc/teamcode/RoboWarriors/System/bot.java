package org.firstinspires.ftc.teamcode.RoboWarriors.System;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;

import java.util.*;

public class bot {

    public configBuilder config = new configBuilder();
    public double flLimit;
    public double frLimit;
    public double blLimit;
    public double brLimit;
    public double inLimit, lmLimit;
    // I always use three characters for servos and two for motors
    // FrontLeft, FrontRight, BackLeft, BackRight \n Intake, Outtake, LaunchingMotor
    public DcMotor fl, fr, bl, br;
    public DcMotor in, ot, lm;
    // Servo Ticker, Turret
    public Servo svt, trt;

    public TeleOp teleop = new TeleOp();
    public Auto auto = new Auto();
    private double limitHelper(double speed, double limit) { return Math.copySign(Math.min(Math.abs(speed), limit), speed); }
    private void botDrive(double fb, double rt, double cw) {
        double flSpeed = Objects.requireNonNull(config.kinematics.get("fl")).calculate(fb, rt, cw);
        double frSpeed = Objects.requireNonNull(config.kinematics.get("fr")).calculate(fb, rt, cw);
        double blSpeed = Objects.requireNonNull(config.kinematics.get("bl")).calculate(fb, rt, cw);
        double brSpeed = Objects.requireNonNull(config.kinematics.get("br")).calculate(fb, rt, cw);

        // Prevent one wheel from being faster than the other //
        double flRatio = limitHelper(flSpeed, flLimit);
        double frRatio = limitHelper(frSpeed, frLimit);
        double blRatio = limitHelper(blSpeed, blLimit);
        double brRatio = limitHelper(brSpeed, brLimit);

        double worst = Math.max(Math.max(flRatio, frRatio), Math.max(blRatio, brRatio));

        if (worst > 1.0) { // One motor is above 1
            flSpeed /= worst;       // shrink all four by the same amount;; Needed for meccanum drive
            frSpeed /= worst;
            blSpeed /= worst;
            brSpeed /= worst;
        }
        //==========================//

        if (fl != null) fl.setPower(flSpeed);
        if (fr != null) fr.setPower(frSpeed);
        if (bl != null) bl.setPower(blSpeed);
        if (br != null) br.setPower(brSpeed);
    }

    public void init(configBuilder initializedConfig) {
        this.config = initializedConfig;

        this.fl = config.fl();
        this.fr = config.fr();
        this.bl = config.bl();
        this.br = config.br();

        // These are one-liner if statements; if (first arg) true: ? runs; else : runs
        this.in = config.hasMotor("intake") ? config.motor("intake") : null;
        this.ot = config.hasMotor("outtake") ? config.motor("outtake") : null;
        this.lm = config.hasMotor("launchingMotor") ? config.motor("launchingMotor") : null;

        this.svt = config.hasServo("svt") ? config.servo("svt") : null;
        this.trt = config.hasServo("turret") ? config.servo("turret") : null;

        this.flLimit = config.getDefaultSpeedLimit("fl");
        this.frLimit = config.getDefaultSpeedLimit("fr");
        this.blLimit = config.getDefaultSpeedLimit("bl");
        this.brLimit = config.getDefaultSpeedLimit("br");
        this.inLimit = config.config.motorPowers.intake.get(0);
        this.lmLimit = config.config.motorPowers.launchingMotor.get(0);
    }

    @FunctionalInterface
    public interface MotorEquation { double calculate(double fb, double rt, double cw); }
    public class TeleOp {
        public void drive(double fb, double rt, double cw) {
            botDrive(fb, rt, cw);
        }

        public void take(String inout, double takePower) {
            if (inout.equals("in")) {
                if (in != null) in.setPower(takePower);
            } else if (inout.equals("out")) {
                if (ot != null) ot.setPower(takePower);
            } else if (inout.equals("lm")) {
                if (lm != null) lm.setPower(takePower);
            }
        }

        /** Sets the specified servo to the specified angle.
         * @param key The Servo you are targeting
         * @param angle The Angle of the servo
         */
        public void servo(String key, double angle) {
            Servo target = config.servo(key);

            if (target != null) {
                target.setPosition(angle / 300.0);
            }
        }

        public double servoPos(Servo key) {
            return key.getPosition();
        }
    }

    public class Auto {
        public void drive(double fb, double rt, double cw) {
            botDrive(fb, rt, cw);
        }

        public void spin(String inout, double speed) {
            if (inout.equals("in") || inout.equals("intake")) {
                double intake = limitHelper(speed, inLimit);
                if (in != null) in.setPower(intake);
            }

            if (inout.equals("out") || inout.equals("outtake") || /* Some people don't know */ inout.equals("outake")) {
                if (lm != null) lm.setPower(0.8);
                if (ot != null) ot.setPower(speed);
            }
        }
    }

    /** Stops all motors based on boolean parameters
     * @param movement Stops the four movement motors
     *  @param inout Stops intake and outtake motors   */
    public void stop(boolean movement, boolean inout) {
        if (movement) {
            if (fl != null) fl.setPower(0);
            if (fr != null) fr.setPower(0);
            if (bl != null) bl.setPower(0);
            if (br != null) br.setPower(0);
        }

        if (inout){
            if (in != null) in.setPower(0);
            if (ot != null) ot.setPower(0);
            if (lm != null) lm.setPower(0);
        }
    }
}
