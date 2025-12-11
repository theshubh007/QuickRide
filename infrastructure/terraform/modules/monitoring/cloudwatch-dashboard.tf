# CloudWatch Dashboard for QuickRide Platform

resource "aws_cloudwatch_dashboard" "quickride_dashboard" {
  dashboard_name = "QuickRide-Platform-Dashboard"

  dashboard_body = jsonencode({
    widgets = [
      # Active Rides Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "rides.active", { stat = "Average" }]
          ]
          period = 300
          stat   = "Average"
          region = data.aws_region.current.name
          title  = "Active Rides"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      # Available Drivers Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "drivers.available", { stat = "Average" }],
            [".", "drivers.busy", { stat = "Average" }]
          ]
          period = 300
          stat   = "Average"
          region = data.aws_region.current.name
          title  = "Driver Availability"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      # Request Rate Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "http.server.requests", { stat = "Sum" }]
          ]
          period = 60
          stat   = "Sum"
          region = data.aws_region.current.name
          title  = "Request Rate (per minute)"
        }
      },
      # Error Rate Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "application.errors", { stat = "Sum" }]
          ]
          period = 300
          stat   = "Sum"
          region = data.aws_region.current.name
          title  = "Error Count"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      # Latency Widget (P50, P95, P99)
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "http.server.request.duration", { stat = "p50", label = "P50" }],
            ["...", { stat = "p95", label = "P95" }],
            ["...", { stat = "p99", label = "P99" }]
          ]
          period = 300
          region = data.aws_region.current.name
          title  = "API Latency (ms)"
          yAxis = {
            left = {
              min = 0
            }
          }
        }
      },
      # Kafka Consumer Lag Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "kafka.consumer.lag", { stat = "Maximum" }]
          ]
          period = 300
          stat   = "Maximum"
          region = data.aws_region.current.name
          title  = "Kafka Consumer Lag"
        }
      },
      # Redis Cache Hit Rate Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [
              {
                expression = "hits / (hits + misses) * 100"
                label      = "Hit Rate %"
                id         = "hit_rate"
              }
            ],
            [var.namespace, "redis.cache.hits", { id = "hits", visible = false }],
            [".", "redis.cache.misses", { id = "misses", visible = false }]
          ]
          period = 300
          region = data.aws_region.current.name
          title  = "Redis Cache Hit Rate"
          yAxis = {
            left = {
              min = 0
              max = 100
            }
          }
        }
      },
      # Ride Lifecycle Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "rides.created", { stat = "Sum", label = "Created" }],
            [".", "rides.completed", { stat = "Sum", label = "Completed" }],
            [".", "rides.cancelled", { stat = "Sum", label = "Cancelled" }]
          ]
          period = 300
          stat   = "Sum"
          region = data.aws_region.current.name
          title  = "Ride Lifecycle Events"
        }
      },
      # Database Query Time Widget
      {
        type = "metric"
        properties = {
          metrics = [
            [var.namespace, "database.query.time", { stat = "Average" }]
          ]
          period = 300
          stat   = "Average"
          region = data.aws_region.current.name
          title  = "Database Query Time (ms)"
        }
      },
      # Service Health Widget
      {
        type = "metric"
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "HealthyHostCount", { stat = "Average" }],
            [".", "UnHealthyHostCount", { stat = "Average" }]
          ]
          period = 60
          stat   = "Average"
          region = data.aws_region.current.name
          title  = "Service Health"
        }
      }
    ]
  })
}

data "aws_region" "current" {}

output "dashboard_name" {
  description = "Name of the CloudWatch dashboard"
  value       = aws_cloudwatch_dashboard.quickride_dashboard.dashboard_name
}
