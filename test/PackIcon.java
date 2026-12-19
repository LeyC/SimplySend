import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Generate smaller, lossless PNG renditions of the approved original for the two display sizes. */
class PackIcon {
    static void render(BufferedImage original,int side,String file)throws Exception{
        BufferedImage input=original;
        do{
            int width=Math.max(side,input.getWidth()/2);
            BufferedImage output=new BufferedImage(width,width,original.getColorModel().hasAlpha()?BufferedImage.TYPE_INT_ARGB:BufferedImage.TYPE_INT_RGB);
            Graphics2D g=output.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(input,0,0,width,width,null);g.dispose();
            input=output;
        }while(input.getWidth()>side);
        if(!ImageIO.write(input,"png",new File(file)))throw new IllegalStateException();
    }
    public static void main(String[] args)throws Exception{
        BufferedImage logo=ImageIO.read(new File("brand/celadon.png"));
        render(logo,192,"app/src/main/assets/celadon.png");
        render(logo,512,"app/src/main/res/drawable-nodpi/celadon.png");
    }
}
