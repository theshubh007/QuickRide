package com.quickride.monitoring.alerting;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cloudwatch.CloudWatchClient;
import software.amazon.awssdk.services.cloudwatch.model.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Manager for creating and managing CloudWatch alarms
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CloudWatchAlarmManager {

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${cloudwatch.namespace:QuickRide}")
    private String namespace;

    @Value("${cloudwatch.alarms.enabled:true}")
    private boolean alarmsEnabled;

    @Value("${cloudwatch.alarms.sns-topic-arn:}")
    private String snsTopicArn;

    @Value("${aws.region:us-east-1}")
    private String awsRegion;

    /**
     * Create standard alarms for the service
     */
    public void createStandardAlarms() {
        if (!alarmsEnabled) {
            log.info("CloudWatch alarms are disabled");
            return;
        }

        try (CloudWatchClient cloudWatch = CloudWatchClient.builder()
                .region(Region.of(awsRegion))
                .build()) {

            createHighErrorRateAlarm(cloudWatch);
            createHighLatencyAlarm(cloudWatch);
            createLowDriverAvailabilityAlarm(cloudWatch);
            
            log.info("CloudWatch alarms created successfully for service: {}", serviceName);
        } catch (Exception e) {
            log.error("Failed to create CloudWatch alarms", e);
        }
    }

    private void createHighErrorRateAlarm(CloudWatchClient cloudWatch) {
        PutMetricAlarmRequest request = PutMetricAlarmRequest.builder()
                .alarmName(serviceName + "-HighErrorRate")
                .alarmDescription("Alert when error rate exceeds 5% for 5 minutes")
                .actionsEnabled(true)
                .alarmActions(snsTopicArn)
                .metricName("application.errors")
                .namespace(namespace)
                .statistic(Statistic.SUM)
                .dimensions(Dimension.builder()
                        .name("Service")
                        .value(serviceName)
                        .build())
                .period(300) // 5 minutes
                .evaluationPeriods(1)
                .threshold(50.0) // More than 50 errors in 5 minutes
                .comparisonOperator(ComparisonOperator.GREATER_THAN_THRESHOLD)
                .treatMissingData("notBreaching")
                .build();

        try {
            cloudWatch.putMetricAlarm(request);
            log.info("Created high error rate alarm");
        } catch (Exception e) {
            log.error("Failed to create high error rate alarm", e);
        }
    }

    private void createHighLatencyAlarm(CloudWatchClient cloudWatch) {
        PutMetricAlarmRequest request = PutMetricAlarmRequest.builder()
                .alarmName(serviceName + "-HighLatency")
                .alarmDescription("Alert when p95 latency exceeds 5 seconds for 5 minutes")
                .actionsEnabled(true)
                .alarmActions(snsTopicArn)
                .metricName("http.server.request.duration")
                .namespace(namespace)
                .extendedStatistic("p95")
                .dimensions(Dimension.builder()
                        .name("Service")
                        .value(serviceName)
                        .build())
                .period(300) // 5 minutes
                .evaluationPeriods(1)
                .threshold(5000.0) // 5 seconds in milliseconds
                .comparisonOperator(ComparisonOperator.GREATER_THAN_THRESHOLD)
                .treatMissingData("notBreaching")
                .build();

        try {
            cloudWatch.putMetricAlarm(request);
            log.info("Created high latency alarm");
        } catch (Exception e) {
            log.error("Failed to create high latency alarm", e);
        }
    }

    private void createLowDriverAvailabilityAlarm(CloudWatchClient cloudWatch) {
        // Only create this alarm for matching-service
        if (!serviceName.contains("matching")) {
            return;
        }

        PutMetricAlarmRequest request = PutMetricAlarmRequest.builder()
                .alarmName(serviceName + "-LowDriverAvailability")
                .alarmDescription("Alert when available drivers drop below 10")
                .actionsEnabled(true)
                .alarmActions(snsTopicArn)
                .metricName("drivers.available")
                .namespace(namespace)
                .statistic(Statistic.AVERAGE)
                .dimensions(Dimension.builder()
                        .name("Service")
                        .value(serviceName)
                        .build())
                .period(300) // 5 minutes
                .evaluationPeriods(2)
                .threshold(10.0)
                .comparisonOperator(ComparisonOperator.LESS_THAN_THRESHOLD)
                .treatMissingData("breaching")
                .build();

        try {
            cloudWatch.putMetricAlarm(request);
            log.info("Created low driver availability alarm");
        } catch (Exception e) {
            log.error("Failed to create low driver availability alarm", e);
        }
    }

    /**
     * Delete all alarms for this service
     */
    public void deleteAlarms() {
        try (CloudWatchClient cloudWatch = CloudWatchClient.builder()
                .region(Region.of(awsRegion))
                .build()) {

            List<String> alarmNames = new ArrayList<>();
            alarmNames.add(serviceName + "-HighErrorRate");
            alarmNames.add(serviceName + "-HighLatency");
            alarmNames.add(serviceName + "-LowDriverAvailability");

            DeleteAlarmsRequest request = DeleteAlarmsRequest.builder()
                    .alarmNames(alarmNames)
                    .build();

            cloudWatch.deleteAlarms(request);
            log.info("Deleted CloudWatch alarms for service: {}", serviceName);
        } catch (Exception e) {
            log.error("Failed to delete CloudWatch alarms", e);
        }
    }
}
