package com.quest.questdemo.helper;

import org.springframework.web.multipart.MultipartFile;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

public class AppHelper {
    
    private static final float COMPRESSION_QUALITY = 0.3f; // Reduced to 30% for maximum compression
    private static final int MAX_WIDTH = 800; // Reduced max dimensions for smaller files
    private static final int MAX_HEIGHT = 800;
    
    /**
     * Compresses and resizes an image to reduce file size with maximum compression
     * 
     * @param file The multipart file containing the image
     * @param format The output format (png or jpeg)
     * @return Compressed image data as byte array
     * @throws IOException If image processing fails
     */
    public static byte[] compressImage(MultipartFile file, String format) throws IOException {
        // Read the original image
        BufferedImage originalImage = ImageIO.read(file.getInputStream());
        
        // Calculate new dimensions while maintaining aspect ratio
        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();
        
        int newWidth = originalWidth;
        int newHeight = originalHeight;
        
        // Resize if image is larger than maximum dimensions
        if (originalWidth > MAX_WIDTH || originalHeight > MAX_HEIGHT) {
            double aspectRatio = (double) originalWidth / originalHeight;
            
            if (originalWidth > originalHeight) {
                newWidth = MAX_WIDTH;
                newHeight = (int) (MAX_WIDTH / aspectRatio);
            } else {
                newHeight = MAX_HEIGHT;
                newWidth = (int) (MAX_HEIGHT * aspectRatio);
            }
        }
        
        // Create resized image with optimized settings
        BufferedImage resizedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = resizedImage.createGraphics();
        
        // Enable high-quality rendering for better compression
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, 
                           RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, 
                           RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                           RenderingHints.VALUE_ANTIALIAS_ON);
        
        g2d.drawImage(originalImage.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH), 0, 0, null);
        g2d.dispose();
        
        // Compress the image with maximum settings
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageOutputStream ios = ImageIO.createImageOutputStream(baos);
        
        ImageWriter writer = ImageIO.getImageWritersByFormatName(format).next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(COMPRESSION_QUALITY);
        }
        
        writer.setOutput(ios);
        writer.write(null, new javax.imageio.IIOImage(resizedImage, null, null), param);
        writer.dispose();
        ios.close();
        
        return baos.toByteArray();
    }
}
