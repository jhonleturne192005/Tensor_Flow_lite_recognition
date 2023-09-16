package com.example.tensor_flow_lite_reconocimiento;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileUtils;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import android.os.FileUtils;

import com.example.tensor_flow_lite_reconocimiento.ml.Celebridades;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.support.common.FileUtil;
import org.tensorflow.lite.support.common.TensorProcessor;
import org.tensorflow.lite.support.common.ops.NormalizeOp;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ops.ResizeOp;
import org.tensorflow.lite.support.label.Category;
import org.tensorflow.lite.support.label.TensorLabel;
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer;


public class MainActivity extends AppCompatActivity implements OnFailureListener {

    /***********************************************/
    //Nombre:JHON BYRON LETURNE PLUAS
    //Curso: 6to Software "A"
    //Materia: Aplicaciones moviles
    /************************************************/

    public static int REQUEST_CAMERA = 111;
    public static int REQUEST_GALLERY = 222;

    Button btn_galeria;
    Button btn_camara;
    TextView txt_resultados;
    ImageView iv_imagen;

    ManagmentFiles managmentFiles;
    Bitmap bitmap;
    List<String> lst_labels;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        managmentFiles=new ManagmentFiles(this,false);
        load_labels();
        init();
    }

    public void init()
    {
        btn_camara=findViewById(R.id.btn_camara);
        btn_galeria=findViewById(R.id.btn_galeria);
        txt_resultados=findViewById(R.id.txt_resultados);
        /****************************************/
        iv_imagen=findViewById(R.id.iv_imagen);
        iv_imagen.setDrawingCacheEnabled(true); //habilita la cache del drawing
        iv_imagen.buildDrawingCache(); //construye la cache
        /****************************************/


        btn_galeria.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v)
            {
                try{
                    Intent i = new Intent(Intent.ACTION_PICK,
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    i.putExtra("REQUEST_GALLERY",REQUEST_GALLERY);
                    cameraLa.launch(i);
                }
                catch (Exception ex){
                    Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+ex.getMessage());
                }
            }
        });



        btn_camara.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    managmentFiles = new ManagmentFiles(MainActivity.this,true);
                    if (managmentFiles.getFile() != null) {
                        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        Uri img_uri = FileProvider.getUriForFile(MainActivity.this,
                                "com.example.tensor_flow_lite_reconocimiento.fileprovider",
                                managmentFiles.getFile());
                        intent.putExtra(MediaStore.EXTRA_OUTPUT, img_uri);
                        intent.putExtra("REQUEST_CAMERA",REQUEST_CAMERA);
                        cameraLa.launch(intent);
                    }
                }catch (Exception ex){
                    Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+ex.getMessage());
                }
            }
        });

    }

    private void load_labels()
    {
        try {
            lst_labels = FileUtil.loadLabels(this, "labels.txt");
        }catch (Exception ex){
            Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+ex.getMessage());
        }

        for(int i=0;i<lst_labels.size();i++){
            Log.i("sdfsdfsdfgf",lst_labels.get(i)+"");
        }
    }


    //Obtiene los resultados de la imagen y la transforma de BitMap a ImputImage
    ActivityResultLauncher<Intent> cameraLa = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    if (result.getResultCode() == RESULT_OK)
                    {
                        try {
                            if (managmentFiles.getRuta_abs() == "") //galeria
                            {
                                iv_imagen.setImageURI(result.getData().getData());
                                bitmap = iv_imagen.getDrawingCache();
                                deteccion_rostros();
                                processImage();
                            } else {  //imagen
                                bitmap = managmentFiles.rotate_image(BitmapFactory.decodeFile(managmentFiles.getRuta_abs()),90);
                                //iv_imagen.setImageBitmap(bitmap);
                                deteccion_rostros();
                                managmentFiles = new ManagmentFiles(MainActivity.this, false);
                                processImage();
                            }
                        }catch (Exception ex){
                            Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+ex.getMessage());
                        }
                    }
                }
            });


    private void processImage()
    {
        try
        {
            //rescalar el bitmap
            Bitmap bitmap_rescalado=Bitmap.createScaledBitmap(bitmap,224,224,true);


            Celebridades model = Celebridades.newInstance(this);

            // Creates inputs for reference.
            TensorBuffer inputFeature0 = TensorBuffer.createFixedSize(new int[]{1, 224, 224, 3}, DataType.FLOAT32);

            ByteBuffer buffer=ByteBuffer.allocate(4*224*224*3);
            buffer.order(ByteOrder.nativeOrder());

            //CREA UN ARRAY DE BITS DONDE EL TAMAÑO SERA DEL TAMAO RESCALADO DEL BITMAP ES DECIR 224X224
            int array[]=new int[224*224];

            bitmap_rescalado.getPixels(array,0,bitmap_rescalado.getWidth(),0,0,bitmap_rescalado.getWidth(),bitmap_rescalado.getHeight());

            //SE DESPLAZA A LA DERECHA LOS BYTES PARA OBTENER LOS BYTES CORRESPONDIENTES A CADA COLOR
            //ASIGNA EL BUFFER LOS VALORES DESDE EL MAS SIGNIFICATIVO AL MENOS SIGNIFICATIVO
            //Y SE LOS NORMALIZA YA QUE LOS VALORES BIENEN DESDE 0 A 255 POR LO CUAL SE LOS DIVIDE PARA OBTENER VALORES ENTRE 0 Y 1
            for(int i=0;i<array.length;i++)
            {
                buffer.putFloat(((array[i]>>16)&0xFF)*(1.f/255));
                buffer.putFloat(((array[i]>>8)&0xFF)*(1.f/255));
                buffer.putFloat((array[i]&0xFF)*(1.f/255));
            }

            //SE ASIGNA AL TENSOR BUFFER EL BUFFER CREADO ANTERIORMENTE
            inputFeature0.loadBuffer(buffer);

            // Runs model inference and gets result.
            Celebridades.Outputs outputs = model.process(inputFeature0);
            TensorBuffer outputFeature0 = outputs.getOutputFeature0AsTensorBuffer();

            //SE ASIGNA LA ETIQUETA CON SU PROBABILIDAD
            TensorLabel labels=new TensorLabel(lst_labels,outputFeature0);

            //SE DEFINE UN FORMATO PARA LOS VALORES EN ESTE CASO ESTOY UTILIZANDO UN ENTERO A CUATRO DECIMALES
            DecimalFormat format=new DecimalFormat("#.####");

            //SACAMOS LA LISTA DE LAS CATEGORIAS DESDE EL OBJETO labels
            List<Category> lst_category=labels.getCategoryList();


            //ALGORITMO DE BURBUJA (ESTO SE HACE PARA ORDENAR Y SACAR LA POSICION MAXIMA DEL VECTOR)
            float [] probabilidades= outputFeature0.getFloatArray();
            float max_value=0f;
            int index=0;
            //BUSCAR EL INDICE EN EL CUAL ESTA EL MAXIMO VALOR
            for(int x=0;x<probabilidades.length;x++){
                if(probabilidades[x]>max_value){
                    max_value=probabilidades[x];
                    index=x;
                }
            }
            Log.i("elnuymeromayor",probabilidades[index]+"");
            float value=labels.getCategoryList().get(index).getScore() * 100;
            if(value>85)
                txt_resultados.setText(labels.getCategoryList().get(index).getLabel() + "\n" + " " +  value+" %");
            else
                txt_resultados.setText("No se reconoce, introduzca una nueva imagen");

            // Releases model resources if no longer used.
            model.close();

        } catch (IOException ex) {
            Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+ex.getMessage());
        }

    }


    public void deteccion_rostros()
    {
        Bitmap bitmap_n = bitmap.copy(Bitmap.Config.ARGB_8888,true);
        Canvas canvas = new Canvas(bitmap_n);
        Paint paint = new Paint();
        paint.setColor(Color.BLUE);
        paint.setStrokeWidth(25);
        paint.setTextSize(10);
        paint.setStyle(Paint.Style.STROKE);

        InputImage image = InputImage.fromBitmap(bitmap_n, 0);
        FaceDetectorOptions options =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                        .build();
        FaceDetector detector = FaceDetection.getClient(options);
        detector.process(image)
                .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                    @Override
                    public void onSuccess(List<Face> faces) {
                        Log.i(Messages.SUCCESS,"hay "+faces.size()+" rostros");
                        //pinta contornos de la cara
                        for(Face face: faces)
                            canvas.drawRect(face.getBoundingBox(),paint);
                        iv_imagen.setImageBitmap(bitmap_n);
                    }
                })
                .addOnFailureListener(MainActivity.this);
    }


    @Override
    public void onFailure(@NonNull Exception e) {
        Log.i(Messages.ERROR_MESSAGE,Messages.ERROR_MESSAGE+" "+e.getMessage());
    }
}
