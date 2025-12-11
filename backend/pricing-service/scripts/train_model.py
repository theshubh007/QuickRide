#!/usr/bin/env python3
"""
ML Model Training Script for QuickRide Pricing Service

This script trains a LightGBM model for dynamic fare prediction using historical ride data.
Requirements: Achieve <25% pricing error on test set.
"""

import pandas as pd
import numpy as np
import lightgbm as lgb
from sklearn.model_selection import train_test_split, cross_val_score
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
import joblib
import logging
from datetime import datetime, timedelta
import os
import argparse
from typing import Tuple, Dict, Any

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)


class PricingModelTrainer:
    """Handles training and validation of the pricing model"""
    
    def __init__(self, model_path: str = "models/pricing_model.pkl"):
        self.model_path = model_path
        self.model = None
        self.feature_columns = [
            'distance', 'duration', 'time_of_day', 'day_of_week',
            'pickup_lat', 'pickup_lng', 'dropoff_lat', 'dropoff_lng',
            'demand_ratio', 'weather_factor'
        ]
        
    def generate_synthetic_data(self, n_samples: int = 50000) -> pd.DataFrame:
        """
        Generate synthetic ride data for training.
        In production, this would be replaced with actual historical data.
        """
        logger.info(f"Generating {n_samples} synthetic ride samples...")
        
        np.random.seed(42)  # For reproducibility
        
        # Generate base features
        data = {
            'distance': np.random.exponential(scale=5.0, size=n_samples),  # km
            'duration': np.random.exponential(scale=15.0, size=n_samples),  # minutes
            'time_of_day': np.random.randint(0, 24, size=n_samples),
            'day_of_week': np.random.randint(0, 7, size=n_samples),
            'pickup_lat': np.random.normal(37.7749, 0.05, size=n_samples),  # SF area
            'pickup_lng': np.random.normal(-122.4194, 0.05, size=n_samples),
            'dropoff_lat': np.random.normal(37.7749, 0.05, size=n_samples),
            'dropoff_lng': np.random.normal(-122.4194, 0.05, size=n_samples),
            'demand_ratio': np.random.beta(2, 5, size=n_samples),  # 0-1 demand
            'weather_factor': np.random.normal(1.0, 0.1, size=n_samples),  # Weather impact
        }
        
        df = pd.DataFrame(data)
        
        # Ensure reasonable bounds
        df['distance'] = np.clip(df['distance'], 0.5, 50.0)
        df['duration'] = np.clip(df['duration'], 2, 120)
        df['demand_ratio'] = np.clip(df['demand_ratio'], 0.1, 1.0)
        df['weather_factor'] = np.clip(df['weather_factor'], 0.8, 1.5)
        
        # Generate realistic fare based on complex pricing logic
        df['fare'] = self._calculate_synthetic_fare(df)
        
        logger.info(f"Generated data shape: {df.shape}")
        logger.info(f"Fare statistics: min={df['fare'].min():.2f}, "
                   f"max={df['fare'].max():.2f}, mean={df['fare'].mean():.2f}")
        
        return df
    
    def _calculate_synthetic_fare(self, df: pd.DataFrame) -> np.ndarray:
        """Calculate synthetic fare using realistic pricing logic"""
        
        # Base fare calculation
        base_fare = 3.0  # Base fare
        distance_rate = 2.5  # Per km
        time_rate = 0.3  # Per minute
        
        fare = base_fare + (df['distance'] * distance_rate) + (df['duration'] * time_rate)
        
        # Time-based surge pricing
        peak_hours = [7, 8, 9, 17, 18, 19]  # Morning and evening peaks
        time_multiplier = np.where(df['time_of_day'].isin(peak_hours), 1.3, 1.0)
        
        # Weekend surge
        weekend_multiplier = np.where(df['day_of_week'].isin([5, 6]), 1.2, 1.0)
        
        # Demand-based surge
        demand_multiplier = 1.0 + (df['demand_ratio'] * 1.5)  # Up to 2.5x surge
        
        # Weather impact
        weather_multiplier = df['weather_factor']
        
        # Apply all multipliers
        fare = fare * time_multiplier * weekend_multiplier * demand_multiplier * weather_multiplier
        
        # Add some noise to make it realistic
        noise = np.random.normal(0, 0.5, size=len(df))
        fare = fare + noise
        
        # Ensure minimum fare
        fare = np.maximum(fare, 5.0)
        
        return fare.round(2)
    
    def prepare_features(self, df: pd.DataFrame) -> Tuple[np.ndarray, np.ndarray]:
        """Prepare features and target for training"""
        
        # Feature engineering
        df_features = df.copy()
        
        # Add derived features
        df_features['is_peak_hour'] = df_features['time_of_day'].isin([7, 8, 9, 17, 18, 19]).astype(int)
        df_features['is_weekend'] = df_features['day_of_week'].isin([5, 6]).astype(int)
        df_features['distance_duration_ratio'] = df_features['distance'] / (df_features['duration'] + 1)
        
        # Update feature columns to include new features
        self.feature_columns.extend(['is_peak_hour', 'is_weekend', 'distance_duration_ratio'])
        
        X = df_features[self.feature_columns].values
        y = df_features['fare'].values
        
        logger.info(f"Feature matrix shape: {X.shape}")
        logger.info(f"Target vector shape: {y.shape}")
        
        return X, y
    
    def train_model(self, X_train: np.ndarray, y_train: np.ndarray, 
                   X_val: np.ndarray, y_val: np.ndarray) -> lgb.LGBMRegressor:
        """Train LightGBM model with hyperparameter optimization"""
        
        logger.info("Training LightGBM model...")
        
        # LightGBM parameters optimized for pricing prediction
        params = {
            'objective': 'regression',
            'metric': 'mae',
            'boosting_type': 'gbdt',
            'num_leaves': 31,
            'learning_rate': 0.05,
            'feature_fraction': 0.9,
            'bagging_fraction': 0.8,
            'bagging_freq': 5,
            'verbose': -1,
            'random_state': 42
        }
        
        # Create and train model
        model = lgb.LGBMRegressor(**params, n_estimators=1000)
        
        # Train with early stopping
        model.fit(
            X_train, y_train,
            eval_set=[(X_val, y_val)],
            callbacks=[lgb.early_stopping(stopping_rounds=50), lgb.log_evaluation(0)]
        )
        
        logger.info(f"Model trained with {model.n_estimators} estimators")
        
        return model
    
    def evaluate_model(self, model: lgb.LGBMRegressor, X_test: np.ndarray, 
                      y_test: np.ndarray) -> Dict[str, float]:
        """Evaluate model performance"""
        
        logger.info("Evaluating model performance...")
        
        # Make predictions
        y_pred = model.predict(X_test)
        
        # Calculate metrics
        mae = mean_absolute_error(y_test, y_pred)
        mse = mean_squared_error(y_test, y_pred)
        rmse = np.sqrt(mse)
        r2 = r2_score(y_test, y_pred)
        
        # Calculate percentage error
        percentage_error = np.mean(np.abs((y_test - y_pred) / y_test)) * 100
        
        metrics = {
            'mae': mae,
            'mse': mse,
            'rmse': rmse,
            'r2': r2,
            'percentage_error': percentage_error
        }
        
        logger.info("Model Performance Metrics:")
        logger.info(f"  MAE: {mae:.3f}")
        logger.info(f"  RMSE: {rmse:.3f}")
        logger.info(f"  R²: {r2:.3f}")
        logger.info(f"  Percentage Error: {percentage_error:.2f}%")
        
        # Check if model meets requirements (<25% error)
        if percentage_error < 25.0:
            logger.info("✅ Model meets accuracy requirement (<25% error)")
        else:
            logger.warning("❌ Model does not meet accuracy requirement (<25% error)")
        
        return metrics
    
    def save_model(self, model: lgb.LGBMRegressor, metrics: Dict[str, float]):
        """Save trained model and metadata"""
        
        # Create models directory if it doesn't exist
        os.makedirs(os.path.dirname(self.model_path), exist_ok=True)
        
        # Save model
        joblib.dump(model, self.model_path)
        logger.info(f"Model saved to {self.model_path}")
        
        # Save metadata
        metadata = {
            'model_type': 'LightGBM',
            'feature_columns': self.feature_columns,
            'training_date': datetime.now().isoformat(),
            'metrics': metrics,
            'model_version': '1.0.0'
        }
        
        metadata_path = self.model_path.replace('.pkl', '_metadata.json')
        import json
        with open(metadata_path, 'w') as f:
            json.dump(metadata, f, indent=2)
        
        logger.info(f"Model metadata saved to {metadata_path}")
    
    def train_and_validate(self, n_samples: int = 50000) -> lgb.LGBMRegressor:
        """Complete training and validation pipeline"""
        
        logger.info("Starting model training pipeline...")
        
        # Generate or load data
        df = self.generate_synthetic_data(n_samples)
        
        # Prepare features
        X, y = self.prepare_features(df)
        
        # Split data
        X_train, X_temp, y_train, y_temp = train_test_split(
            X, y, test_size=0.4, random_state=42
        )
        X_val, X_test, y_val, y_test = train_test_split(
            X_temp, y_temp, test_size=0.5, random_state=42
        )
        
        logger.info(f"Data split - Train: {X_train.shape[0]}, "
                   f"Val: {X_val.shape[0]}, Test: {X_test.shape[0]}")
        
        # Train model
        model = self.train_model(X_train, y_train, X_val, y_val)
        
        # Evaluate model
        metrics = self.evaluate_model(model, X_test, y_test)
        
        # Save model
        self.save_model(model, metrics)
        
        return model


def main():
    """Main training script"""
    
    parser = argparse.ArgumentParser(description='Train QuickRide pricing model')
    parser.add_argument('--samples', type=int, default=50000,
                       help='Number of training samples to generate')
    parser.add_argument('--model-path', type=str, default='models/pricing_model.pkl',
                       help='Path to save the trained model')
    
    args = parser.parse_args()
    
    # Initialize trainer
    trainer = PricingModelTrainer(model_path=args.model_path)
    
    try:
        # Train and validate model
        model = trainer.train_and_validate(n_samples=args.samples)
        
        logger.info("✅ Model training completed successfully!")
        
    except Exception as e:
        logger.error(f"❌ Model training failed: {str(e)}")
        raise


if __name__ == "__main__":
    main()