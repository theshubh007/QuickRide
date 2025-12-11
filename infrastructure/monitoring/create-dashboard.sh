#!/bin/bash

# Create CloudWatch Dashboard for QuickRide Platform
# This script creates a comprehensive monitoring dashboard

set -e

DASHBOARD_NAME="QuickRide-Platform-Dashboard"
REGION="us-east-1"

echo "Creating CloudWatch Dashboard: $DASHBOARD_NAME"

# Create the dashboard
aws cloudwatch put-dashboard \
    --dashboard-name "$DASHBOARD_NAME" \
    --dashboard-body file://cloudwatch-dashboard.json \
    --region "$REGION"

echo "✅ Dashboard created successfully!"
echo "🔗 View at: https://$REGION.console.aws.amazon.com/cloudwatch/home?region=$REGION#dashboards:name=$DASHBOARD_NAME"

# Create additional service-specific dashboards
echo "Creating service-specific dashboards..."

# Auth Service Dashboard
cat > auth-service-dashboard.json << 'EOF'
{
    "widgets": [
        {
            "type": "metric",
            "x": 0,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Auth", "LoginAttempts" ],
                    [ ".", "LoginSuccesses" ],
                    [ ".", "LoginFailures" ],
                    [ ".", "RegistrationAttempts" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "Authentication Metrics",
                "period": 300,
                "stat": "Sum"
            }
        },
        {
            "type": "metric",
            "x": 12,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Auth", "JWTTokensIssued" ],
                    [ ".", "JWTTokensValidated" ],
                    [ ".", "JWTTokensExpired" ],
                    [ ".", "TokenBlacklistSize" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "JWT Token Metrics",
                "period": 300,
                "stat": "Sum"
            }
        }
    ]
}
EOF

aws cloudwatch put-dashboard \
    --dashboard-name "QuickRide-Auth-Service" \
    --dashboard-body file://auth-service-dashboard.json \
    --region "$REGION"

# Pricing Service Dashboard
cat > pricing-service-dashboard.json << 'EOF'
{
    "widgets": [
        {
            "type": "metric",
            "x": 0,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Pricing", "FareEstimations" ],
                    [ ".", "FareCalculations" ],
                    [ ".", "ModelPredictions" ],
                    [ ".", "SurgeActivations" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "Pricing Service Metrics",
                "period": 300,
                "stat": "Sum"
            }
        },
        {
            "type": "metric",
            "x": 12,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Pricing", "ModelLatency" ],
                    [ ".", "PredictionAccuracy" ],
                    [ ".", "SurgeMultiplier" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "ML Model Performance",
                "period": 300,
                "stat": "Average"
            }
        }
    ]
}
EOF

aws cloudwatch put-dashboard \
    --dashboard-name "QuickRide-Pricing-Service" \
    --dashboard-body file://pricing-service-dashboard.json \
    --region "$REGION"

# Matching Service Dashboard
cat > matching-service-dashboard.json << 'EOF'
{
    "widgets": [
        {
            "type": "metric",
            "x": 0,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Matching", "MatchingRequests" ],
                    [ ".", "SuccessfulMatches" ],
                    [ ".", "FailedMatches" ],
                    [ ".", "MatchingTimeouts" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "Matching Performance",
                "period": 300,
                "stat": "Sum"
            }
        },
        {
            "type": "metric",
            "x": 12,
            "y": 0,
            "width": 12,
            "height": 6,
            "properties": {
                "metrics": [
                    [ "QuickRide/Matching", "AverageMatchingRadius" ],
                    [ ".", "DriversInRadius" ],
                    [ ".", "MatchingScore" ]
                ],
                "view": "timeSeries",
                "stacked": false,
                "region": "us-east-1",
                "title": "Matching Algorithm Metrics",
                "period": 300,
                "stat": "Average"
            }
        }
    ]
}
EOF

aws cloudwatch put-dashboard \
    --dashboard-name "QuickRide-Matching-Service" \
    --dashboard-body file://matching-service-dashboard.json \
    --region "$REGION"

echo "✅ All dashboards created successfully!"

# Clean up temporary files
rm -f auth-service-dashboard.json pricing-service-dashboard.json matching-service-dashboard.json

echo "📊 Available Dashboards:"
echo "  1. QuickRide-Platform-Dashboard (Main)"
echo "  2. QuickRide-Auth-Service"
echo "  3. QuickRide-Pricing-Service"
echo "  4. QuickRide-Matching-Service"