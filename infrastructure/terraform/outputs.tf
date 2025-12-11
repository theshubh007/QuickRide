output "eks_cluster_endpoint" {
  description = "EKS cluster endpoint"
  value       = module.eks.cluster_endpoint
}

output "eks_cluster_name" {
  description = "EKS cluster name"
  value       = module.eks.cluster_name
}

output "rds_endpoint" {
  description = "RDS MySQL primary endpoint"
  value       = aws_db_instance.quickride_db.endpoint
}

output "rds_replica_endpoint" {
  description = "RDS MySQL read replica endpoint"
  value       = aws_db_instance.quickride_db_replica.endpoint
}

output "redis_endpoint" {
  description = "ElastiCache Redis endpoint"
  value       = aws_elasticache_cluster.quickride_redis.cache_nodes[0].address
}

output "kafka_bootstrap_brokers" {
  description = "MSK Kafka bootstrap brokers"
  value       = aws_msk_cluster.quickride_kafka.bootstrap_brokers_tls
}

output "vpc_id" {
  description = "VPC ID"
  value       = module.vpc.vpc_id
}

output "ecr_repositories" {
  description = "ECR repository URLs"
  value = {
    api_gateway      = aws_ecr_repository.api_gateway.repository_url
    auth_service     = aws_ecr_repository.auth_service.repository_url
    user_service     = aws_ecr_repository.user_service.repository_url
    ride_service     = aws_ecr_repository.ride_service.repository_url
    matching_service = aws_ecr_repository.matching_service.repository_url
    pricing_service  = aws_ecr_repository.pricing_service.repository_url
  }
}
