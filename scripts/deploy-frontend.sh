#!/bin/bash

# Frontend Deployment Script for QuickRide Platform
# Deploys React applications to S3 with CloudFront CDN

set -e

# Configuration
AWS_REGION="${AWS_REGION:-us-east-1}"
ENVIRONMENT="${ENVIRONMENT:-production}"
DOMAIN_NAME="${DOMAIN_NAME:-quickride.com}"

# S3 Bucket names
RIDER_BUCKET="app.${DOMAIN_NAME}"
DRIVER_BUCKET="driver.${DOMAIN_NAME}"
ADMIN_BUCKET="admin.${DOMAIN_NAME}"

# CloudFront Distribution IDs (will be created if not exist)
RIDER_DISTRIBUTION_ID=""
DRIVER_DISTRIBUTION_ID=""
ADMIN_DISTRIBUTION_ID=""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}🚀 QuickRide Frontend Deployment${NC}"
echo "=================================="
echo "Environment: $ENVIRONMENT"
echo "Region: $AWS_REGION"
echo "Domain: $DOMAIN_NAME"
echo ""

# Function to check if AWS CLI is configured
check_aws_cli() {
    if ! command -v aws &> /dev/null; then
        echo -e "${RED}❌ AWS CLI is not installed${NC}"
        exit 1
    fi
    
    if ! aws sts get-caller-identity &> /dev/null; then
        echo -e "${RED}❌ AWS CLI is not configured${NC}"
        exit 1
    fi
    
    echo -e "${GREEN}✅ AWS CLI is configured${NC}"
}

# Function to create S3 bucket with proper configuration
create_s3_bucket() {
    local bucket_name="$1"
    local app_name="$2"
    
    echo -e "${YELLOW}📦 Setting up S3 bucket: $bucket_name${NC}"
    
    # Create bucket if it doesn't exist
    if ! aws s3api head-bucket --bucket "$bucket_name" 2>/dev/null; then
        if [ "$AWS_REGION" = "us-east-1" ]; then
            aws s3api create-bucket --bucket "$bucket_name"
        else
            aws s3api create-bucket \
                --bucket "$bucket_name" \
                --region "$AWS_REGION" \
                --create-bucket-configuration LocationConstraint="$AWS_REGION"
        fi
        echo -e "${GREEN}✅ Created S3 bucket: $bucket_name${NC}"
    else
        echo -e "${GREEN}✅ S3 bucket already exists: $bucket_name${NC}"
    fi
    
    # Configure bucket for static website hosting
    aws s3api put-bucket-website \
        --bucket "$bucket_name" \
        --website-configuration '{
            "IndexDocument": {"Suffix": "index.html"},
            "ErrorDocument": {"Key": "index.html"}
        }'
    
    # Set bucket policy for public read access
    cat > /tmp/bucket-policy.json << EOF
{
    "Version": "2012-10-17",
    "Statement": [
        {
            "Sid": "PublicReadGetObject",
            "Effect": "Allow",
            "Principal": "*",
            "Action": "s3:GetObject",
            "Resource": "arn:aws:s3:::${bucket_name}/*"
        }
    ]
}
EOF
    
    aws s3api put-bucket-policy \
        --bucket "$bucket_name" \
        --policy file:///tmp/bucket-policy.json
    
    # Configure CORS
    cat > /tmp/cors-config.json << EOF
{
    "CORSRules": [
        {
            "AllowedHeaders": ["*"],
            "AllowedMethods": ["GET", "HEAD"],
            "AllowedOrigins": ["*"],
            "ExposeHeaders": ["ETag"],
            "MaxAgeSeconds": 3000
        }
    ]
}
EOF
    
    aws s3api put-bucket-cors \
        --bucket "$bucket_name" \
        --cors-configuration file:///tmp/cors-config.json
    
    echo -e "${GREEN}✅ Configured S3 bucket for static hosting${NC}"
}

# Function to create CloudFront distribution
create_cloudfront_distribution() {
    local bucket_name="$1"
    local app_name="$2"
    
    echo -e "${YELLOW}🌐 Setting up CloudFront distribution for $app_name${NC}"
    
    # Create distribution configuration
    cat > /tmp/distribution-config.json << EOF
{
    "CallerReference": "${app_name}-$(date +%s)",
    "Comment": "QuickRide ${app_name} Distribution",
    "DefaultCacheBehavior": {
        "TargetOriginId": "${bucket_name}",
        "ViewerProtocolPolicy": "redirect-to-https",
        "MinTTL": 0,
        "DefaultTTL": 86400,
        "MaxTTL": 31536000,
        "Compress": true,
        "ForwardedValues": {
            "QueryString": false,
            "Cookies": {"Forward": "none"}
        },
        "TrustedSigners": {
            "Enabled": false,
            "Quantity": 0
        }
    },
    "Origins": {
        "Quantity": 1,
        "Items": [
            {
                "Id": "${bucket_name}",
                "DomainName": "${bucket_name}.s3-website-${AWS_REGION}.amazonaws.com",
                "CustomOriginConfig": {
                    "HTTPPort": 80,
                    "HTTPSPort": 443,
                    "OriginProtocolPolicy": "http-only"
                }
            }
        ]
    },
    "Enabled": true,
    "PriceClass": "PriceClass_100",
    "CustomErrorResponses": {
        "Quantity": 1,
        "Items": [
            {
                "ErrorCode": 404,
                "ResponsePagePath": "/index.html",
                "ResponseCode": "200",
                "ErrorCachingMinTTL": 300
            }
        ]
    }
}
EOF
    
    # Create distribution
    local distribution_output=$(aws cloudfront create-distribution \
        --distribution-config file:///tmp/distribution-config.json \
        --output json)
    
    local distribution_id=$(echo "$distribution_output" | jq -r '.Distribution.Id')
    local domain_name=$(echo "$distribution_output" | jq -r '.Distribution.DomainName')
    
    echo -e "${GREEN}✅ Created CloudFront distribution: $distribution_id${NC}"
    echo -e "${BLUE}🔗 Distribution URL: https://$domain_name${NC}"
    
    echo "$distribution_id"
}

# Function to build and deploy a React app
deploy_app() {
    local app_path="$1"
    local app_name="$2"
    local bucket_name="$3"
    local api_url="$4"
    
    echo -e "\n${YELLOW}🏗️  Building and deploying $app_name...${NC}"
    
    # Navigate to app directory
    cd "$app_path"
    
    # Create production environment file
    cat > .env.production << EOF
REACT_APP_API_URL=$api_url
REACT_APP_MAPBOX_TOKEN=\${REACT_APP_MAPBOX_TOKEN}
REACT_APP_WS_URL=wss://api.${DOMAIN_NAME}/ws
REACT_APP_ENVIRONMENT=$ENVIRONMENT
GENERATE_SOURCEMAP=false
EOF
    
    # Install dependencies
    echo -e "${BLUE}📦 Installing dependencies...${NC}"
    npm ci --production
    
    # Build the application
    echo -e "${BLUE}🔨 Building application...${NC}"
    npm run build
    
    # Deploy to S3
    echo -e "${BLUE}☁️  Deploying to S3...${NC}"
    aws s3 sync build/ "s3://$bucket_name" \
        --delete \
        --cache-control "public, max-age=31536000" \
        --exclude "*.html" \
        --exclude "service-worker.js"
    
    # Deploy HTML files with shorter cache
    aws s3 sync build/ "s3://$bucket_name" \
        --delete \
        --cache-control "public, max-age=0, must-revalidate" \
        --include "*.html" \
        --include "service-worker.js"
    
    echo -e "${GREEN}✅ Deployed $app_name to S3${NC}"
    
    # Return to original directory
    cd - > /dev/null
}

# Function to invalidate CloudFront cache
invalidate_cloudfront() {
    local distribution_id="$1"
    local app_name="$2"
    
    if [ -n "$distribution_id" ]; then
        echo -e "${YELLOW}🔄 Invalidating CloudFront cache for $app_name...${NC}"
        
        aws cloudfront create-invalidation \
            --distribution-id "$distribution_id" \
            --paths "/*" > /dev/null
        
        echo -e "${GREEN}✅ CloudFront invalidation created${NC}"
    fi
}

# Main deployment process
main() {
    echo -e "${BLUE}🔍 Checking prerequisites...${NC}"
    check_aws_cli
    
    # Determine API URL based on environment
    if [ "$ENVIRONMENT" = "production" ]; then
        API_URL="https://api.${DOMAIN_NAME}/api/v1"
    else
        API_URL="https://api-${ENVIRONMENT}.${DOMAIN_NAME}/api/v1"
    fi
    
    echo -e "${BLUE}🌐 API URL: $API_URL${NC}"
    
    # Create S3 buckets
    create_s3_bucket "$RIDER_BUCKET" "rider-portal"
    create_s3_bucket "$DRIVER_BUCKET" "driver-portal"
    create_s3_bucket "$ADMIN_BUCKET" "admin-portal"
    
    # Deploy applications
    deploy_app "frontend/rider-portal" "Rider Portal" "$RIDER_BUCKET" "$API_URL"
    deploy_app "frontend/driver-portal" "Driver Portal" "$DRIVER_BUCKET" "$API_URL"
    deploy_app "frontend/admin-portal" "Admin Portal" "$ADMIN_BUCKET" "$API_URL"
    
    # Create CloudFront distributions if needed
    if [ "$ENVIRONMENT" = "production" ]; then
        echo -e "\n${YELLOW}🌐 Setting up CloudFront distributions...${NC}"
        
        RIDER_DISTRIBUTION_ID=$(create_cloudfront_distribution "$RIDER_BUCKET" "rider-portal")
        DRIVER_DISTRIBUTION_ID=$(create_cloudfront_distribution "$DRIVER_BUCKET" "driver-portal")
        ADMIN_DISTRIBUTION_ID=$(create_cloudfront_distribution "$ADMIN_BUCKET" "admin-portal")
        
        # Invalidate caches
        invalidate_cloudfront "$RIDER_DISTRIBUTION_ID" "Rider Portal"
        invalidate_cloudfront "$DRIVER_DISTRIBUTION_ID" "Driver Portal"
        invalidate_cloudfront "$ADMIN_DISTRIBUTION_ID" "Admin Portal"
    fi
    
    # Clean up temporary files
    rm -f /tmp/bucket-policy.json /tmp/cors-config.json /tmp/distribution-config.json
    
    echo -e "\n${GREEN}🎉 Frontend deployment completed successfully!${NC}"
    echo -e "${BLUE}📱 Applications deployed:${NC}"
    echo -e "  • Rider Portal: https://$RIDER_BUCKET"
    echo -e "  • Driver Portal: https://$DRIVER_BUCKET"
    echo -e "  • Admin Portal: https://$ADMIN_BUCKET"
    
    if [ "$ENVIRONMENT" = "production" ]; then
        echo -e "\n${BLUE}🌐 CloudFront URLs (may take 15-20 minutes to be fully available):${NC}"
        echo -e "  • Rider Portal: Check AWS Console for distribution URL"
        echo -e "  • Driver Portal: Check AWS Console for distribution URL"
        echo -e "  • Admin Portal: Check AWS Console for distribution URL"
    fi
    
    echo -e "\n${YELLOW}📝 Next steps:${NC}"
    echo -e "  1. Configure custom domain names in Route 53"
    echo -e "  2. Set up SSL certificates"
    echo -e "  3. Update DNS records to point to CloudFront distributions"
    echo -e "  4. Test all applications thoroughly"
}

# Run main function
main "$@"