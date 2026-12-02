package org.firstinspires.ftc.teamcode.RoboWarriors.System;

/*
 * TurretTagCamera: finds the BIOBUZZ AprilTag cluster the turret aims at. Written by Claude
 * for Sean (Robo Warriors), set up like Brogan M. Pratt's AprilTagWebcam (same 640x480,
 * no live view, 6 ms exposure / gain 240), but for FTC SDK 12.0, which this repo uses.
 *
 * Why a new class: in SDK 12 the BIOBUZZ field has no single tags, only four 4-tag
 * clusters, and AprilTagDetection no longer has .id / .metadata / .center (they moved to
 * AprilTagSingleDetection). Brogan's AprilTagWebcam uses those, so it won't build on 12.0,
 * and his getTagBySpecificId(20) would never find a BIOBUZZ tag. His file is left as is.
 *
 * Cluster names in the SDK's BIOBUZZ library: "RED SCORING" (tags 30-33),
 * "RED AUDIENCE" (34-37), "BLUE AUDIENCE" (38-41), "BLUE SCORING" (42-45).
 * Untested on hardware.
 */

import android.util.Size;

import com.qualcomm.robotcore.hardware.HardwareMap;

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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class TurretTagCamera {
    // Name of the webcam in the Control Hub configuration (Brogan's code uses "Webcam 1").
    public static String WEBCAM_NAME = "Webcam 1";
    // Short exposure cuts motion blur while the turret moves (Brogan's values).
    public static int EXPOSURE_MS = 6;
    public static int GAIN = 240;

    private AprilTagProcessor aprilTagProcessor;
    private VisionPortal visionPortal;
    private List<AprilTagDetection> detections = new ArrayList<>();
    private boolean exposureSet = false;

    public void init(HardwareMap hwMap) {
        init(hwMap, WEBCAM_NAME);
    }

    public void init(HardwareMap hwMap, String webcamName) {
        aprilTagProcessor = new AprilTagProcessor.Builder()
                .setTagLibrary(AprilTagGameDatabase.getBioBuzzTagLibrary())
                .setDrawTagID(false)
                .setDrawTagOutline(false)
                .setDrawAxes(false)
                .setDrawCubeProjection(false)
                .setOutputUnits(DistanceUnit.CM, AngleUnit.DEGREES)
                .build();

        visionPortal = new VisionPortal.Builder()
                .setCamera(hwMap.get(WebcamName.class, webcamName))
                .setCameraResolution(new Size(640, 480))
                .enableLiveView(false) // reduce latency
                .addProcessor(aprilTagProcessor)
                .build();
    }

    /**
     * Sets manual exposure once the camera is streaming. Doesn't block: call it every
     * loop (init_loop and loop) until it returns true.
     */
    public boolean trySetExposure() {
        if (exposureSet) return true;
        if (visionPortal == null || visionPortal.getCameraState() != VisionPortal.CameraState.STREAMING) {
            return false;
        }
        ExposureControl exposure = visionPortal.getCameraControl(ExposureControl.class);
        if (exposure.getMode() != ExposureControl.Mode.Manual) {
            exposure.setMode(ExposureControl.Mode.Manual);
        }
        exposure.setExposure(EXPOSURE_MS, TimeUnit.MILLISECONDS);
        GainControl gain = visionPortal.getCameraControl(GainControl.class);
        gain.setGain(GAIN);
        exposureSet = true;
        return true;
    }

    public boolean isExposureSet() {
        return exposureSet;
    }

    public void update() {
        detections = aprilTagProcessor.getDetections();
    }

    /** The detection of the named cluster (e.g. "BLUE SCORING"), or null if not seen. */
    public AprilTagDetection getCluster(String clusterName) {
        for (AprilTagDetection detection : detections) {
            if (detection instanceof AprilTagClusterDetection) {
                AprilTagClusterDetection cluster = (AprilTagClusterDetection) detection;
                if (cluster.metadata != null && cluster.metadata.name.equalsIgnoreCase(clusterName)) {
                    return cluster;
                }
            }
        }
        return null;
    }

    /** One line for telemetry. */
    public String describe(AprilTagDetection detection) {
        if (detection == null) return "none";
        String name = "?";
        int found = 0;
        if (detection instanceof AprilTagClusterDetection) {
            AprilTagClusterDetection cluster = (AprilTagClusterDetection) detection;
            if (cluster.metadata != null) name = cluster.metadata.name;
            found = cluster.percentClusterFound;
        }
        if (detection.ftcPose == null) return String.format("%s (%d%% of cluster), no pose", name, found);
        return String.format("%s (%d%% of cluster)  bearing %.1f deg  range %.0f cm",
                name, found, detection.ftcPose.bearing, detection.ftcPose.range);
    }

    public int count() {
        return detections.size();
    }

    public void stop() {
        if (visionPortal != null) {
            visionPortal.close();
        }
    }
}