package com.example.tensor_flow_lite_reconocimiento;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ManagmentFiles
{
    Context context;
    String ruta_abs;

    File file;

    public ManagmentFiles(Context context,Boolean band){
        setRuta_abs("");
        if(band) {
            this.context = context;
            try {
                temporal_file();
            } catch (Exception ex) {
                Log.i(Messages.ERROR_MESSAGE, Messages.ERROR_MESSAGE + " " + ex.getMessage());
            }
        }
    }


    //crea el archivo de imagen temporal
    public void temporal_file() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
        setRuta_abs(image.getAbsolutePath());
        setFile(image);
    }



    //ROTA LA IMAGEN
    public Bitmap rotate_image(Bitmap bitmap, float angle) {
        Matrix matrix = new Matrix();
        matrix.postRotate(angle);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(),
                matrix, true);
    }

    public String getRuta_abs() {
        return ruta_abs;
    }

    public void setRuta_abs(String ruta_abs) {
        this.ruta_abs = ruta_abs;
    }

    public File getFile() {
        return file;
    }

    public void setFile(File file) {
        this.file = file;
    }
}
