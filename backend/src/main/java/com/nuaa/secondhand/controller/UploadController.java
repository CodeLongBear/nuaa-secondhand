package com.nuaa.secondhand.controller;

import com.nuaa.secondhand.dto.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.UUID;

/** 图片上传（存本地 uploads/ 目录）。校验大小、按文件头魔数确定真实格式，并二次解码验证。 */
@RestController
@RequestMapping("/upload")
public class UploadController {

    /** 单张图片上限：5MB */
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    /** 支持的类型：jpg / png / gif */
    private static final Set<String> ALLOWED = Set.of("jpg", "png", "gif");

    @PostMapping
    public Result upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.fail("文件为空");
        }
        if (file.getSize() > MAX_SIZE) {
            return Result.fail("图片大小不能超过 5MB");
        }

        // 1. 按文件头魔数确定真实格式，不信任用户上传的扩展名
        String format;
        try (InputStream in = file.getInputStream()) {
            format = detectFormat(in);
        } catch (IOException e) {
            return Result.fail("读取文件失败");
        }
        if (format == null || !ALLOWED.contains(format)) {
            return Result.fail("仅支持 jpg / png / gif 图片");
        }

        // 2. 二次解码验证，防止伪造文件头的损坏文件
        try (InputStream in = file.getInputStream()) {
            if (ImageIO.read(in) == null) {
                return Result.fail("图片文件损坏或无法解码");
            }
        } catch (IOException e) {
            return Result.fail("图片解析失败");
        }

        // 3. 以检测到的真实格式作为扩展名，写入明确的 uploads 目录
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + format;
        File dir = new File(System.getProperty("user.dir"), "uploads");
        if (!dir.exists() && !dir.mkdirs()) {
            return Result.fail("上传目录创建失败");
        }
        try {
            file.transferTo(new File(dir, filename).getAbsoluteFile());
        } catch (IOException e) {
            return Result.fail("上传失败：" + e.getMessage());
        }
        return Result.ok("/uploads/" + filename);
    }

    /** 读取文件头判断真实图片格式（JPEG/PNG/GIF 魔数） */
    private String detectFormat(InputStream in) throws IOException {
        byte[] head = in.readNBytes(12);
        if (head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (head.length >= 8 && (head[0] & 0xFF) == 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G') {
            return "png";
        }
        if (head.length >= 6 && head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8') {
            return "gif";
        }
        return null;
    }
}
