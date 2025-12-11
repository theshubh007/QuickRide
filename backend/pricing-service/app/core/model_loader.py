import lightgbm as lgb
import logging
import os
from pathlib import Path
from typing import Optional
import numpy as np

from app.core.config import settings

logger = logging.getLogger(__name__)


class ModelLoader:
    """Handles loading and managing the LightGBM model"""
    
    def __init__(self):
        self.model: Optional[lgb.Booster] = None
        self.model_version: str = settings.MODEL_VERSION
        self.model_path: str = settings.MODEL_PATH
        
    def load_model(self) -> None:
        """Load the LightGBM model from disk"""
        try:
            model_file = Path(self.model_path)
            
            if not model_file.exists():
                logger.warning(f"Model file not found at {self.model_path}, creating dummy model")
                self._create_dummy_model()
                return
            
            logger.info(f"Loading model from {self.model_path}")
            self.model = lgb.Booster(model_file=str(model_file))
            logger.info(f"Model loaded successfully (version: {self.model_version})")
            
        except Exception as e:
            logger.error(f"Error loading model: {e}")
            logger.warning("Creating dummy model as fallback")
            self._create_dummy_model()
    
    def _create_dummy_model(self) -> None:
        """Create a dummy model for development/testing"""
        logger.info("Creating dummy LightGBM model")
        
        # Create dummy training data
        X_train = np.random.rand(100, 5)
        y_train = np.random.rand(100) * 50 + 10  # Random fares between 10-60
        
        # Create dataset
        train_data = lgb.Dataset(X_train, label=y_train)
        
        # Train a simple model
        params = {
            'objective': 'regression',
            'metric': 'rmse',
            'num_leaves': 31,
            'learning_rate': 0.05,
            'verbose': -1
        }
        
        self.model = lgb.train(params, train_data, num_boost_round=10)
        logger.info("Dummy model created successfully")
    
    def predict(self, features: np.ndarray) -> float:
        """Make a prediction using the loaded model"""
        if self.model is None:
            raise ValueError("Model not loaded")
        
        try:
            prediction = self.model.predict(features)[0]
            return float(prediction)
        except Exception as e:
            logger.error(f"Error making prediction: {e}")
            raise
    
    def reload_model(self) -> None:
        """Hot-reload the model from disk"""
        logger.info("Reloading model...")
        self.load_model()
        logger.info("Model reloaded successfully")
    
    def get_model_info(self) -> dict:
        """Get information about the loaded model"""
        return {
            "version": self.model_version,
            "path": self.model_path,
            "loaded": self.model is not None,
            "num_features": self.model.num_feature() if self.model else 0
        }
