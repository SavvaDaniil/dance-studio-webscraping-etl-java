package org.dancestudioparser;


import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.minio.MinioClient;
import org.dancestudioparser.load.LoadPipeline;
import org.dancestudioparser.shared.config.DanceStudioWebsiteConfiguration;
import org.dancestudioparser.extract.ExtractPipeline;
import org.dancestudioparser.extract.ExtractPrices;
import org.dancestudioparser.extract.ExtractSchedules;
import org.dancestudioparser.extract.ExtractWorkshops;
import org.dancestudioparser.shared.config.DatabaseConfiguration;
import org.dancestudioparser.shared.config.MinioConfiguration;
import org.dancestudioparser.shared.storage.S3Storage;
import org.dancestudioparser.shared.util.ParquetReaderUtil;
import org.dancestudioparser.shared.util.ParquetWriterUtil;
import org.dancestudioparser.transform.TransformPipeline;

import java.time.LocalDateTime;

public class Main {

    private final static boolean IS_DEBUG = true;

    public static void main(String[] args) throws Exception {

        final DanceStudioWebsiteConfiguration danceStudioWebsiteConfiguration = new DanceStudioWebsiteConfiguration();
        final ExtractPrices extractPrices = new ExtractPrices(danceStudioWebsiteConfiguration);
        final ExtractWorkshops extractWorkshops = new ExtractWorkshops(danceStudioWebsiteConfiguration);
        final ExtractSchedules extractSchedules = new ExtractSchedules(danceStudioWebsiteConfiguration);
        final ParquetReaderUtil parquetReaderUtil = new ParquetReaderUtil();
        final ParquetWriterUtil parquetWriterUtil = new ParquetWriterUtil();


        final MinioConfiguration minioConfiguration = new MinioConfiguration();
        final MinioClient minioClient = MinioClient.builder()
                .endpoint(minioConfiguration.getEndpoint())
                .credentials(
                        minioConfiguration.getAccessKey(),
                        minioConfiguration.getSecretKey()
                )
                .build();
        final S3Storage s3Storage = new S3Storage(
                minioClient,
                minioConfiguration.getBucketName()
        );

        final ExtractPipeline extractPipeline =
                new ExtractPipeline(
                        extractPrices,
                        extractSchedules,
                        extractWorkshops,
                        parquetWriterUtil,
                        s3Storage
                );

        final TransformPipeline transformPipeline = new TransformPipeline(
                parquetReaderUtil,
                parquetWriterUtil,
                s3Storage
        );

        final LoadPipeline loadPipeline = new LoadPipeline(
                parquetReaderUtil,
                new DatabaseConfiguration(),
                s3Storage
        );

        if(IS_DEBUG){
            System.out.println("Start extracting");
        }

        final LocalDateTime extractAt = LocalDateTime.now();
        try (Playwright playwright = Playwright.create()) {
            try (Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
            )) {
                Page page = browser.newPage();
                page.setDefaultTimeout(60_000);

                extractPipeline.run(extractAt, page, true);
            }
        }

        if(IS_DEBUG){
            System.out.println("--- Finish extract\nStart transforming");
        }
        transformPipeline.run(extractAt, true);

        if(IS_DEBUG){
            System.out.println("--- Finish transforming\nStart loading");
        }
        loadPipeline.run(extractAt, true);
        if(IS_DEBUG){
            System.out.println("--- Finish loading");
        }

        minioClient.close();
    }
}