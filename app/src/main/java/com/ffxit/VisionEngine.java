package com.ffxit;

import android.content.Context;
import android.graphics.Bitmap;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.Collections;

public class VisionEngine {
    private OrtEnvironment env;
    private OrtSession session;
    private boolean ready = false;

    public VisionEngine(Context ctx) {
        try {
            env = OrtEnvironment.getEnvironment();
            InputStream is = ctx.getAssets().open("best.onnx");
            byte[] model = new byte[is.available()];
            is.read(model);
            is.close();
            session = env.createSession(model, new OrtSession.SessionOptions());
            ready = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void detect(Bitmap bitmap, DetectionCallback callback) {
        if (!ready || bitmap == null) return;
        
        try {
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, 640, 640, true);
            FloatBuffer buffer = FloatBuffer.allocate(1 * 3 * 640 * 640);
            int[] pixels = new int[640 * 640];
            resized.getPixels(pixels, 0, 640, 0, 0, 640, 640);

            for (int i = 0; i < 640 * 640; i++) {
                int p = pixels[i];
                buffer.put((p & 0xFF) / 255.0f);
                buffer.put(((p >> 8) & 0xFF) / 255.0f);
                buffer.put(((p >> 16) & 0xFF) / 255.0f);
            }
            buffer.rewind();

            long[] shape = {1, 3, 640, 640};
            OnnxTensor input = OnnxTensor.createTensor(env, buffer, shape);
            OrtSession.Result result = session.run(Collections.singletonMap("images", input));

            float[][][] output = (float[][][]) result.get(0).getValue();
            
            for (int i = 0; i < 8400; i++) {
                float confianca = output[0][4][i];
                if (confianca > 0.35) {
                    int melhorClasse = -1;
                    float maiorScore = 0;
                    for (int c = 0; c < 80; c++) {
                        float score = output[0][5 + c][i];
                        if (score > maiorScore) {
                            maiorScore = score;
                            melhorClasse = c;
                        }
                    }

                    if (melhorClasse == 0) {
                        float x = output[0][0][i] * (bitmap.getWidth() / 640f);
                        float y = output[0][1][i] * (bitmap.getHeight() / 640f);
                        float w = output[0][2][i] * (bitmap.getWidth() / 640f);
                        float h = output[0][3][i] * (bitmap.getHeight() / 640f);
                        
                        callback.onEnemyFound(x - w/2, y - h/2, w, h, confianca);
                        break;
                    }
                }
            }

            input.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public interface DetectionCallback {
        void onEnemyFound(float x, float y, float w, float h, float confidence);
    }
}
