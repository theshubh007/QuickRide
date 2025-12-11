#!/usr/bin/env python3
"""
QuickRide ML Model Setup Script

This script sets up the ML model for the pricing service.
It can either train a new model or download a pre-trained one.
"""

import os
import sys
import logging
from pathlib import Path

# Add the app directory to Python path
sys.path.append(str(Path(__file__).parent / "app"))

from scripts.train_model import PricingModelTrainer

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)


def setup_model():
    """Set up the ML model for the pricing service"""
    
    model_dir = Path("models")
    model_path = model_dir / "lightgbm_model.txt"
    
    logger.info("🤖 QuickRide ML Model Setup")
    logger.info("=" * 50)
    
    # Create models directory if it doesn't exist
    model_dir.mkdir(exist_ok=True)
    
    # Check if model already exists
    if model_path.exists():
        logger.info(f"✅ Model already exists at {model_path}")
        
        # Ask user if they want to retrain
        response = input("Do you want to retrain the model? (y/N): ").lower().strip()
        if response not in ['y', 'yes']:
            logger.info("Using existing model")
            return
    
    # Train new model
    logger.info("🏋️ Training new LightGBM model...")
    logger.info("This may take a few minutes...")
    
    try:
        # Initialize trainer
        trainer = PricingModelTrainer(model_path=str(model_path))
        
        # Train model with synthetic data
        model = trainer.train_and_validate(n_samples=50000)
        
        logger.info("✅ Model training completed successfully!")
        logger.info(f"📁 Model saved to: {model_path}")
        
        # Verify model file exists
        if model_path.exists():
            file_size = model_path.stat().st_size / 1024  # KB
            logger.info(f"📊 Model file size: {file_size:.1f} KB")
        
        logger.info("\n🎉 ML Model setup complete!")
        logger.info("The pricing service is now ready to make predictions.")
        
    except Exception as e:
        logger.error(f"❌ Model training failed: {e}")
        logger.error("The service will use rule-based pricing as fallback.")
        raise


def verify_model():
    """Verify the model is working correctly"""
    
    logger.info("\n🔍 Verifying model...")
    
    try:
        from app.core.model_loader import ModelLoader
        import numpy as np
        
        # Load model
        loader = ModelLoader()
        loader.load_model()
        
        # Test prediction
        test_features = np.array([[5.0, 15, 14, 2, 37.7749, -122.4194, 37.7849, -122.4094, 0.5, 1.0]])
        prediction = loader.predict(test_features)
        
        logger.info(f"✅ Model verification successful!")
        logger.info(f"📊 Test prediction: ${prediction:.2f}")
        
        return True
        
    except Exception as e:
        logger.error(f"❌ Model verification failed: {e}")
        return False


if __name__ == "__main__":
    try:
        setup_model()
        verify_model()
        
        print("\n" + "=" * 60)
        print("🚀 QUICKRIDE ML MODEL READY!")
        print("=" * 60)
        print("Next steps:")
        print("1. Start the pricing service: uvicorn app.main:app --reload")
        print("2. Test the API: POST /api/v1/pricing/estimate")
        print("3. Monitor model performance in production")
        print("=" * 60)
        
    except KeyboardInterrupt:
        logger.info("\n⏹️ Setup cancelled by user")
    except Exception as e:
        logger.error(f"\n💥 Setup failed: {e}")
        sys.exit(1)