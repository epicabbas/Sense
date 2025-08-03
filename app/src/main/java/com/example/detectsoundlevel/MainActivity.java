package com.example.detectsoundlevel;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.content.pm.PackageManager;
import android.graphics.Color;

import android.media.MediaRecorder;
import android.os.Bundle;

import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import static android.Manifest.permission.RECORD_AUDIO;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;


public class MainActivity extends AppCompatActivity {
    Button sensorStartButton, sensorStopButton;
    String AudioSavePathInDevice = null;
    MediaRecorder mediaRecorder;
    public static final int RequestPermissionCode = 1;

    boolean recordingActive = false;
    private boolean permissionToRecordAccepted = false;
    private LineChart graphChart;
    private Thread thread;
    private boolean plot = true;

    private Handler handler;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        handler = new Handler();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        sensorStartButton = (Button) findViewById(R.id.button);
        sensorStopButton = (Button) findViewById(R.id.button2);
        sensorStopButton.setEnabled(false);
        requestPermission();
        graphChart = (LineChart) findViewById(R.id.chart1);
        graphChart.getDescription().setEnabled(true);
        graphChart.getDescription().setText("");
        graphChart.setTouchEnabled(true);
        graphChart.setDragEnabled(true);
        graphChart.setScaleEnabled(true);
        graphChart.setDrawGridBackground(false);
        graphChart.setPinchZoom(true);
        graphChart.setBackgroundColor(Color.WHITE);
        LineData data = new LineData();
        data.setValueTextColor(Color.WHITE);
        graphChart.setData(data);
        Legend l = graphChart.getLegend();
        l.setForm(Legend.LegendForm.SQUARE);
        l.setTextColor(Color.WHITE);

        XAxis xl = graphChart.getXAxis();
        xl.setDrawLabels(true);
        xl.setTextColor(Color.WHITE);
        xl.setDrawGridLines(true);
        xl.setAvoidFirstLastClipping(true);
        xl.setEnabled(true);

        xl.setValueFormatter(new TimeAxisValueFormatter());

        xl.setLabelRotationAngle(45f);

        YAxis leftAxis = graphChart.getAxisLeft();
        leftAxis.setTextColor(Color.WHITE);
        leftAxis.setDrawGridLines(false);
        leftAxis.setAxisMaximum(10f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setDrawGridLines(true);

        leftAxis.setValueFormatter(new DecibelAxisValueFormatter());


        YAxis rightAxis = graphChart.getAxisRight();
        rightAxis.setEnabled(false);
        graphChart.getAxisLeft().setDrawGridLines(false);
        graphChart.getXAxis().setDrawGridLines(false);
        graphChart.setDrawBorders(false);
        sensorStartButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                // Record to the external cache directory for visibility
                AudioSavePathInDevice = getExternalCacheDir().getAbsolutePath();
                AudioSavePathInDevice += "/audiorecordtest.3gp";
                MediaRecorderReady();
                try {
                    mediaRecorder.prepare();
                    mediaRecorder.start();
                    feedMultiple();

                } catch (IllegalStateException e) {
                    e.printStackTrace();
                } catch (IOException e) {
                    e.printStackTrace();        }
                sensorStartButton.setEnabled(false);
                sensorStopButton.setEnabled(true);

                Toast.makeText(MainActivity.this, "started",
                        Toast.LENGTH_LONG).show();   }});



        sensorStopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                mediaRecorder.stop();

                sensorStopButton.setEnabled(false);

                sensorStartButton.setEnabled(true);

                recordingActive = false;

                Toast.makeText(MainActivity.this, "Stopped",
                        Toast.LENGTH_LONG).show();
            }
        });

    }

    private void addEntry(MediaRecorder mediaRecorder) {
        LineData data = graphChart.getData();
        if (data != null) {
            ILineDataSet set = data.getDataSetByIndex(0);
            if (set == null) {
                set = createSet();
                data.addDataSet(set);
            }

            data.addEntry(new Entry(set.getEntryCount(), mediaRecorder.getMaxAmplitude()/1000), 0);
            data.notifyDataChanged();
            graphChart.notifyDataSetChanged();
            graphChart.setVisibleXRangeMaximum(100);

            graphChart.moveViewToX(data.getEntryCount());

        }
    }

    private LineDataSet createSet() {
        LineDataSet set = new LineDataSet(null, "Sound levels");
        set.setAxisDependency(YAxis.AxisDependency.LEFT);
        set.setLineWidth(3f);
        graphChart.setBackgroundColor(Color.BLACK);
        set.setColor(Color.rgb(0, 255, 0));
        graphChart.setBackgroundColor(Color.BLACK);
        graphChart.setDrawGridBackground(false);

        set.setHighlightEnabled(false);
        set.setDrawValues(false);
        set.setDrawCircles(false);
        set.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        set.setCubicIntensity(0.2f);
        return set;
    }

    private void feedMultiple() {

        if (thread != null){
            thread.interrupt();
        }

        thread = new Thread(new Runnable() {

            @Override
            public void run() {
                while (true){
                    plot = true;
                    try {

                        Thread.sleep(100);

                        if(plot){
                            handler.post(new Runnable() {
                                @Override
                                public void run() {
                                    addEntry(mediaRecorder);
                                }
                            });
                        }

                    } catch (InterruptedException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                }
            }
        });

        thread.start();
    }
    public void MediaRecorderReady() {
        mediaRecorder = new MediaRecorder();

        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
        mediaRecorder.setOutputFile(AudioSavePathInDevice);

    }
    private void requestPermission() {
        ActivityCompat.requestPermissions(MainActivity.this,
                new String[]{RECORD_AUDIO}, RequestPermissionCode);   }


    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode){
            case RequestPermissionCode: permissionToRecordAccepted  = grantResults[0] == PackageManager.PERMISSION_GRANTED;
                break;        }
        if (!permissionToRecordAccepted ) finish();
    }

    public class TimeAxisValueFormatter extends ValueFormatter {

        private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        @Override
        public String getAxisLabel(float value, AxisBase axis) {
            long millis = (long) value * 1000;
            return sdf.format(new Date(millis));
        }
    }

    public class DecibelAxisValueFormatter extends ValueFormatter {

        @Override
        public String getAxisLabel(float value, AxisBase axis) {
            return String.format(Locale.getDefault(), "%.1f dB", value);
        }
    }
}