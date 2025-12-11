# CloudWatch Alarms for QuickRide Platform

variable "service_name" {
  description = "Name of the service"
  type        = string
}

variable "namespace" {
  description = "CloudWatch namespace"
  type        = string
  default     = "QuickRide"
}

variable "sns_topic_arn" {
  description = "SNS topic ARN for alarm notifications"
  type        = string
}

variable "alarm_email" {
  description = "Email address for alarm notifications"
  type        = string
}

# SNS Topic for Alarms
resource "aws_sns_topic" "alarms" {
  name = "${var.service_name}-alarms"
  
  tags = {
    Service = var.service_name
    Purpose = "CloudWatch Alarms"
  }
}

resource "aws_sns_topic_subscription" "alarm_email" {
  topic_arn = aws_sns_topic.alarms.arn
  protocol  = "email"
  endpoint  = var.alarm_email
}

# High Error Rate Alarm
resource "aws_cloudwatch_metric_alarm" "high_error_rate" {
  alarm_name          = "${var.service_name}-HighErrorRate"
  alarm_description   = "Alert when error rate exceeds 5% for 5 minutes"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  metric_name         = "application.errors"
  namespace           = var.namespace
  period              = 300
  statistic           = "Sum"
  threshold           = 50
  treat_missing_data  = "notBreaching"

  dimensions = {
    Service = var.service_name
  }

  alarm_actions = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "High"
  }
}

# High Latency Alarm (P95)
resource "aws_cloudwatch_metric_alarm" "high_latency" {
  alarm_name          = "${var.service_name}-HighLatency"
  alarm_description   = "Alert when p95 latency exceeds 5 seconds for 5 minutes"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  metric_name         = "http.server.request.duration"
  namespace           = var.namespace
  period              = 300
  extended_statistic  = "p95"
  threshold           = 5000
  treat_missing_data  = "notBreaching"

  dimensions = {
    Service = var.service_name
  }

  alarm_actions = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "Medium"
  }
}

# Low Driver Availability Alarm (for matching-service only)
resource "aws_cloudwatch_metric_alarm" "low_driver_availability" {
  count = var.service_name == "matching-service" ? 1 : 0
  
  alarm_name          = "${var.service_name}-LowDriverAvailability"
  alarm_description   = "Alert when available drivers drop below 10"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 2
  metric_name         = "drivers.available"
  namespace           = var.namespace
  period              = 300
  statistic           = "Average"
  threshold           = 10
  treat_missing_data  = "breaching"

  dimensions = {
    Service = var.service_name
  }

  alarm_actions = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "Critical"
  }
}

# High Kafka Consumer Lag Alarm
resource "aws_cloudwatch_metric_alarm" "high_kafka_lag" {
  alarm_name          = "${var.service_name}-HighKafkaLag"
  alarm_description   = "Alert when Kafka consumer lag exceeds 1000 messages"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "kafka.consumer.lag"
  namespace           = var.namespace
  period              = 300
  statistic           = "Maximum"
  threshold           = 1000
  treat_missing_data  = "notBreaching"

  dimensions = {
    Service = var.service_name
  }

  alarm_actions = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "Medium"
  }
}

# Database Connection Errors Alarm
resource "aws_cloudwatch_metric_alarm" "database_errors" {
  alarm_name          = "${var.service_name}-DatabaseErrors"
  alarm_description   = "Alert when database errors occur"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  metric_name         = "database.errors"
  namespace           = var.namespace
  period              = 300
  statistic           = "Sum"
  threshold           = 10
  treat_missing_data  = "notBreaching"

  dimensions = {
    Service = var.service_name
  }

  alarm_actions = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "High"
  }
}

# Redis Cache Low Hit Rate Alarm
resource "aws_cloudwatch_metric_alarm" "low_cache_hit_rate" {
  alarm_name          = "${var.service_name}-LowCacheHitRate"
  alarm_description   = "Alert when Redis cache hit rate drops below 60%"
  comparison_operator = "LessThanThreshold"
  evaluation_periods  = 2
  
  metric_query {
    id          = "hit_rate"
    expression  = "hits / (hits + misses) * 100"
    label       = "Cache Hit Rate"
    return_data = true
  }
  
  metric_query {
    id = "hits"
    metric {
      metric_name = "redis.cache.hits"
      namespace   = var.namespace
      period      = 300
      stat        = "Sum"
      dimensions = {
        Service = var.service_name
      }
    }
  }
  
  metric_query {
    id = "misses"
    metric {
      metric_name = "redis.cache.misses"
      namespace   = var.namespace
      period      = 300
      stat        = "Sum"
      dimensions = {
        Service = var.service_name
      }
    }
  }
  
  threshold          = 60
  treat_missing_data = "notBreaching"
  alarm_actions      = [aws_sns_topic.alarms.arn]
  
  tags = {
    Service  = var.service_name
    Severity = "Low"
  }
}

# Outputs
output "sns_topic_arn" {
  description = "ARN of the SNS topic for alarms"
  value       = aws_sns_topic.alarms.arn
}

output "alarm_names" {
  description = "Names of created alarms"
  value = [
    aws_cloudwatch_metric_alarm.high_error_rate.alarm_name,
    aws_cloudwatch_metric_alarm.high_latency.alarm_name,
    aws_cloudwatch_metric_alarm.high_kafka_lag.alarm_name,
    aws_cloudwatch_metric_alarm.database_errors.alarm_name,
    aws_cloudwatch_metric_alarm.low_cache_hit_rate.alarm_name,
  ]
}
